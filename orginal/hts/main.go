package main

import (
	"bufio"
	"fmt"
	"os"
	"path/filepath"
	"regexp"
	"strings"

	"github.com/xuri/excelize/v2"
)

type LogData struct {
	IP      string
	Dates   []string
	Sicil   string
	Methods []string
	URLs    []string
}

var monthMap = map[string]string{
	"Jan": "01", "Feb": "02", "Mar": "03",
	"Apr": "04", "May": "05", "Jun": "06",
	"Jul": "07", "Aug": "08", "Sep": "09",
	"Oct": "10", "Nov": "11", "Dec": "12",
}

func main() {
	logDir := "./logs" // Log dosyalarının olduğu klasör
	outputFile := "summary.xlsx"

	dataMap := make(map[string]*LogData)

	logRegex := regexp.MustCompile(`^(\S+) - - \[(\d{2})/(\w{3})/(\d{4}):.*\] "(\S+) (\S+) HTTP`)
	sicilRegex := regexp.MustCompile(`sicil=(\d+)`)

	// Tüm log dosyalarını tara
	filepath.Walk(logDir, func(path string, info os.FileInfo, err error) error {
		if err != nil {
			return err
		}
		if info.IsDir() || !strings.HasPrefix(info.Name(), "localhost_access_log") {
			return nil
		}

		file, err := os.Open(path)
		if err != nil {
			return err
		}
		defer file.Close()

		scanner := bufio.NewScanner(file)
		for scanner.Scan() {
			line := scanner.Text()
			matches := logRegex.FindStringSubmatch(line)
			if len(matches) < 7 {
				continue
			}

			ip := matches[1]
			day := matches[2]
			month := matches[3]
			year := matches[4]
			method := matches[5]
			url := matches[6]

			monthNum := monthMap[month]
			date := fmt.Sprintf("%s.%s.%s", day, monthNum, year)

			if _, exists := dataMap[ip]; !exists {
				dataMap[ip] = &LogData{IP: ip}
			}
			entry := dataMap[ip]

			if !contains(entry.Dates, date) {
				entry.Dates = append(entry.Dates, date)
			}
			if !contains(entry.Methods, method) {
				entry.Methods = append(entry.Methods, method)
			}
			if !contains(entry.URLs, url) {
				entry.URLs = append(entry.URLs, url)
			}

			if m := sicilRegex.FindStringSubmatch(url); len(m) > 1 {
				if entry.Sicil == "" {
					entry.Sicil = m[1]
				}
			}
		}

		return nil
	})

	// Eksik sicilleri doldur
	for _, entry := range dataMap {
		if entry.Sicil == "" {
			entry.Sicil = "YOK"
		}
	}

	// Excel oluştur
	f := excelize.NewFile()
	sheet := "LogSummary"
	index, _ := f.NewSheet(sheet)

	// Başlık stili
	headerStyle, _ := f.NewStyle(&excelize.Style{
		Font: &excelize.Font{
			Bold:  true,
			Size:  14,
			Color: "#FFFFFF",
		},
		Fill: excelize.Fill{
			Type:    "pattern",
			Color:   []string{"#4F81BD"}, // Mavi arka plan
			Pattern: 1,
		},
		Alignment: &excelize.Alignment{
			Horizontal: "center",
			Vertical:   "center",
		},
	})

	// Başlıklar
	headers := []string{"IP", "Tarihler", "Giriş Sayısı", "Sicil", "Methodlar", "URLler"}
	for i, h := range headers {
		cell, _ := excelize.CoordinatesToCellName(i+1, 1)
		f.SetCellValue(sheet, cell, h)
	}
	f.SetCellStyle(sheet, "A1", "F1", headerStyle)
	f.SetRowHeight(sheet, 1, 25)

	// Veri ekleme
	row := 2
	for _, entry := range dataMap {
		f.SetCellValue(sheet, fmt.Sprintf("A%d", row), entry.IP)
		f.SetCellValue(sheet, fmt.Sprintf("B%d", row), strings.Join(entry.Dates, ","))
		f.SetCellValue(sheet, fmt.Sprintf("C%d", row), len(entry.Dates)) // Giriş Sayısı
		f.SetCellValue(sheet, fmt.Sprintf("D%d", row), entry.Sicil)
		f.SetCellValue(sheet, fmt.Sprintf("E%d", row), strings.Join(entry.Methods, ","))
		f.SetCellValue(sheet, fmt.Sprintf("F%d", row), strings.Join(entry.URLs, ","))
		row++
	}

	// Otomatik sütun genişliği
	for col := 1; col <= len(headers); col++ {
		colName, _ := excelize.ColumnNumberToName(col)
		f.SetColWidth(sheet, colName, colName, 25)
	}

	f.SetActiveSheet(index)
	if err := f.SaveAs(outputFile); err != nil {
		fmt.Println("Excel kaydedilemedi:", err)
		return
	}

	fmt.Println("Excel dosyası oluşturuldu:", outputFile)
}

func contains(slice []string, val string) bool {
	for _, s := range slice {
		if s == val {
			return true
		}
	}
	return false
}
