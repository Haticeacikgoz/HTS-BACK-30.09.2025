package com.siber.siberanaliz.service.hts.ortakanaliz;

import com.siber.siberanaliz.repository.verideposu.hts.*;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OrtakAnalizDetayService {

    private final GsmGorusmeRepository gsmGorusmeRepository;
    private final InternetBaglantiGPRSRepository internetBaglantiGPRSRepository;
    private final InternetBaglantiWAPRepository internetBaglantiWAPRepository;
    private final MesajBilgileriRepository mesajBilgileriRepository;
    private final SabitTelefonGorusmeRepository sabitTelefonGorusmeRepository;
    private final UluslararasiGorusmeRepository uluslararasiGorusmeRepository;
    private final STHGorusmeRepository sthGorusmeRepository;

    public OrtakAnalizDetayService(GsmGorusmeRepository gsmGorusmeRepository, InternetBaglantiGPRSRepository internetBaglantiGPRSRepository, InternetBaglantiWAPRepository internetBaglantiWAPRepository, MesajBilgileriRepository mesajBilgileriRepository, SabitTelefonGorusmeRepository sabitTelefonGorusmeRepository, UluslararasiGorusmeRepository uluslararasiGorusmeRepository, STHGorusmeRepository sthGorusmeRepository) {
        this.gsmGorusmeRepository = gsmGorusmeRepository;
        this.internetBaglantiGPRSRepository = internetBaglantiGPRSRepository;
        this.internetBaglantiWAPRepository = internetBaglantiWAPRepository;
        this.mesajBilgileriRepository = mesajBilgileriRepository;
        this.sabitTelefonGorusmeRepository = sabitTelefonGorusmeRepository;
        this.uluslararasiGorusmeRepository = uluslararasiGorusmeRepository;
        this.sthGorusmeRepository = sthGorusmeRepository;
    }

    @Transactional
    public List<?> getTopCallersBazs(String table, Long excelFileId, String bazKaynak, String numara, String digerNumara) {
        switch (table) {
            case "baz.gsmgorusme":
                return gsmGorusmeRepository.findTopCallers(excelFileId, bazKaynak, numara, digerNumara);
            case "baz.gprs":
                return internetBaglantiGPRSRepository.findTopCallers(excelFileId, bazKaynak, numara, digerNumara);
            case "baz.wap":
                return internetBaglantiWAPRepository.findTopCallers(excelFileId, bazKaynak, numara, digerNumara);
            case "baz.mesajbilgileri":
                return mesajBilgileriRepository.findTopCallers(excelFileId, bazKaynak, numara, digerNumara);
            case "baz.sabittelefongorusme":
                return sabitTelefonGorusmeRepository.findTopCallers(excelFileId, bazKaynak, numara, digerNumara);
            case "baz.uluslararasigorusme":
                return uluslararasiGorusmeRepository.findTopCallers(excelFileId, bazKaynak, numara, digerNumara);
            case "baz.sthgorusme":
                return sthGorusmeRepository.findTopCallers(excelFileId, bazKaynak, numara, digerNumara);
            default:
                throw new IllegalArgumentException("Geçersiz tablo adı: " + table);
        }
    }

    @Transactional
    public String getTopCallersBazsGeoJson(String table, Long excelFileId, String bazKaynak, String numara, String digerNumara) {
        switch (table) {
            case "baz.gsmgorusme":
                return gsmGorusmeRepository.findTopCallersGeoJson(excelFileId, bazKaynak, numara, digerNumara);
            case "baz.gprs":
                return internetBaglantiGPRSRepository.findTopCallersGeoJson(excelFileId, bazKaynak, numara, digerNumara);
            case "baz.wap":
                return internetBaglantiWAPRepository.findTopCallersGeoJson(excelFileId, bazKaynak, numara, digerNumara);
            default:
                throw new IllegalArgumentException("Geçersiz tablo adı: " + table);
        }
    }

    @Transactional
    public String getTopDateCallersBazsGeoJson(String table, Long excelFileId, String bazKaynak, String numara, String digerNumara , String tarih) {
        switch (table) {
            case "baz.gsmgorusme":
                return gsmGorusmeRepository.findDateTopCallersGeoJson(excelFileId, bazKaynak, numara, digerNumara, tarih);
            case "baz.gprs":
                return internetBaglantiGPRSRepository.findDateTopCallersGeoJson(excelFileId, bazKaynak, numara, digerNumara, tarih);
            case "baz.wap":
                return internetBaglantiWAPRepository.findDateTopCallersGeoJson(excelFileId, bazKaynak, numara, digerNumara, tarih);
            default:
                throw new IllegalArgumentException("Geçersiz tablo adı: " + table);
        }
    }

    @Transactional
    public List<?> getTopDateCallersBazs(String table, Long excelFileId, String bazKaynak, String numara, String digerNumara, String tarih) {
        switch (table) {
            case "baz.gsmgorusme":
                return gsmGorusmeRepository.findDateTopCallers(excelFileId, bazKaynak, numara, digerNumara, tarih);
            case "baz.gprs":
                return internetBaglantiGPRSRepository.findDateTopCallers(excelFileId, bazKaynak, numara, digerNumara, tarih);
            case "baz.wap":
                return internetBaglantiWAPRepository.findDateTopCallers(excelFileId, bazKaynak, numara, digerNumara, tarih);
            case "baz.mesajbilgileri":
                return mesajBilgileriRepository.findDateTopCallers(excelFileId, bazKaynak, numara, digerNumara, tarih);
            case "baz.sabittelefongorusme":
                return sabitTelefonGorusmeRepository.findDateTopCallers(excelFileId, bazKaynak, numara, digerNumara, tarih);
            case "baz.uluslararasigorusme":
                return uluslararasiGorusmeRepository.findDateTopCallers(excelFileId, bazKaynak, numara, digerNumara, tarih);
            case "baz.sthgorusme":
                return sthGorusmeRepository.findDateTopCallers(excelFileId, bazKaynak, numara, digerNumara, tarih);
            default:
                throw new IllegalArgumentException("Geçersiz tablo adı: " + table);
        }
    }

    @Transactional
    public List<?> getCommonSubsPhone(String table, Long excelFileId, String bazKaynak, String numara, String gorustuguNumaralar) {
        if ("baz".equalsIgnoreCase(bazKaynak)) {
            List<String> digerNumaraList = null;
            if (gorustuguNumaralar != null && !gorustuguNumaralar.isEmpty()) {
                digerNumaraList = Arrays.stream(gorustuguNumaralar.split(","))
                        .map(String::trim) // Her bir değerin başında ve sonunda boşluk varsa temizlenir
                        .collect(Collectors.toList());
            }
            switch (table) {
                case "baz.gsmgorusme":
                    return gsmGorusmeRepository.findCommonSubsPhone(excelFileId, bazKaynak, numara, digerNumaraList);
                case "baz.mesajbilgileri":
                    return mesajBilgileriRepository.findCommonSubsPhone(excelFileId, bazKaynak, numara, digerNumaraList);
                case "baz.sthgorusme":
                    return sthGorusmeRepository.findCommonSubsPhone(excelFileId, bazKaynak, numara, digerNumaraList);
                default:
                    throw new IllegalArgumentException("Geçersiz tablo adı: " + table);
            }
        } else {
            List<String> numaraList = null;
            if (gorustuguNumaralar != null && !gorustuguNumaralar.isEmpty()) {
                numaraList = Arrays.stream(gorustuguNumaralar.split(","))
                        .map(String::trim) // Her bir değerin başında ve sonunda boşluk varsa temizlenir
                        .collect(Collectors.toList());
            }
            String digerNumara = numara;
            switch (table) {
                case "baz.gsmgorusme":
                    return gsmGorusmeRepository.otherFindCommonSubsPhone(excelFileId, bazKaynak, digerNumara, numaraList);
                case "baz.mesajbilgileri":
                    return mesajBilgileriRepository.otherFindCommonSubsPhone(excelFileId, bazKaynak, digerNumara, numaraList);
                case "baz.sthgorusme":
                    return sthGorusmeRepository.otherFindCommonSubsPhone(excelFileId, bazKaynak, digerNumara, numaraList);
                default:
                    throw new IllegalArgumentException("Geçersiz tablo adı: " + table);
            }
        }
    }

    @Transactional
    public List<?> getCommonPhone(String table, Long excelFileId, String bazKaynak, String ortakNumara, String gorusulenNumaralar) {
        if ("baz".equalsIgnoreCase(bazKaynak)) {
            List<String> numaraList = null;
            if (gorusulenNumaralar != null && !gorusulenNumaralar.isEmpty()) {
                numaraList = Arrays.stream(gorusulenNumaralar.split(","))
                        .map(String::trim) // Her bir değerin başında ve sonunda boşluk varsa temizlenir
                        .collect(Collectors.toList());
            }
            switch (table) {
                case "baz.gsmgorusme":
                    return gsmGorusmeRepository.findCommonPhone(excelFileId, bazKaynak, ortakNumara, numaraList);
                case "baz.mesajbilgileri":
                    return mesajBilgileriRepository.findCommonPhone(excelFileId, bazKaynak, ortakNumara, numaraList);
                case "baz.sabittelefongorusme":
                    return sabitTelefonGorusmeRepository.findCommonPhone(excelFileId, bazKaynak, ortakNumara, numaraList);
                case "baz.uluslararasigorusme":
                    return uluslararasiGorusmeRepository.findCommonPhone(excelFileId, bazKaynak, ortakNumara, numaraList);
                case "baz.sthgorusme":
                    return sthGorusmeRepository.findCommonPhone(excelFileId, bazKaynak, ortakNumara, numaraList);
                default:
                    throw new IllegalArgumentException("Geçersiz tablo adı: " + table);
            }
        } else {
            List<String> digerNumaraList = null;
            if (gorusulenNumaralar != null && !gorusulenNumaralar.isEmpty()) {
                digerNumaraList = Arrays.stream(gorusulenNumaralar.split(","))
                        .map(String::trim) // Her bir değerin başında ve sonunda boşluk varsa temizlenir
                        .collect(Collectors.toList());
            }
            switch (table) {
                case "baz.gsmgorusme":
                    return gsmGorusmeRepository.otherFindCommonPhone(excelFileId, bazKaynak, ortakNumara, digerNumaraList);
                case "baz.mesajbilgileri":
                    return mesajBilgileriRepository.otherFindCommonPhone(excelFileId, bazKaynak, ortakNumara, digerNumaraList);
                case "baz.sabittelefongorusme":
                    return sabitTelefonGorusmeRepository.otherFindCommonPhone(excelFileId, bazKaynak, ortakNumara, digerNumaraList);
                case "baz.uluslararasigorusme":
                    return uluslararasiGorusmeRepository.otherFindCommonPhone(excelFileId, bazKaynak, ortakNumara, digerNumaraList);
                case "baz.sthgorusme":
                    return sthGorusmeRepository.otherFindCommonPhone(excelFileId, bazKaynak, ortakNumara, digerNumaraList);
                default:
                    throw new IllegalArgumentException("Geçersiz tablo adı: " + table);
            }
        }
    }

    @Transactional
    public List<?> getCommonIdentity(String table, Long excelFileId, String bazKaynak, String ortakTc, String numaralar) {
        if ("baz".equalsIgnoreCase(bazKaynak)) {
            List<String> numaraList = null;
            if (numaralar != null && !numaralar.isEmpty()) {
                numaraList = Arrays.stream(numaralar.split(","))
                        .map(String::trim) // Her bir değerin başında ve sonunda boşluk varsa temizlenir
                        .collect(Collectors.toList());
            }
            switch (table) {
                case "baz.gsmgorusme":
                    return gsmGorusmeRepository.findCommonIdentity(excelFileId, bazKaynak, ortakTc, numaraList);
                case "baz.sabittelefongorusme":
                    return sabitTelefonGorusmeRepository.findCommonIdentity(excelFileId, bazKaynak, ortakTc, numaraList);
                case "baz.uluslararasigorusme":
                    return uluslararasiGorusmeRepository.findCommonIdentity(excelFileId, bazKaynak, ortakTc, numaraList);
                case "baz.sthgorusme":
                    return sthGorusmeRepository.findCommonIdentity(excelFileId, bazKaynak, ortakTc, numaraList);
                default:
                    throw new IllegalArgumentException("Geçersiz tablo adı: " + table);
            }
        } else {
            List<String> digerNumaraList = null;
            if (numaralar != null && !numaralar.isEmpty()) {
                digerNumaraList = Arrays.stream(numaralar.split(","))
                        .map(String::trim) // Her bir değerin başında ve sonunda boşluk varsa temizlenir
                        .collect(Collectors.toList());
            }
            switch (table) {
                case "baz.gsmgorusme":
                    return gsmGorusmeRepository.otherFindCommonIdentity(excelFileId, bazKaynak, ortakTc, digerNumaraList);
                case "baz.sabittelefongorusme":
                    return sabitTelefonGorusmeRepository.otherFindCommonIdentity(excelFileId, bazKaynak, ortakTc, digerNumaraList);
                case "baz.uluslararasigorusme":
                    return uluslararasiGorusmeRepository.otherFindCommonIdentity(excelFileId, bazKaynak, ortakTc, digerNumaraList);
                case "baz.sthgorusme":
                    return sthGorusmeRepository.otherFindCommonIdentity(excelFileId, bazKaynak, ortakTc, digerNumaraList);
                default:
                    throw new IllegalArgumentException("Geçersiz tablo adı: " + table);
            }
        }
    }

    @Transactional
    public List<?> getCommonBaz(String table, Long excelFileId, String bazKaynak, String ortakBazlar, String numaralar) {
        if ("baz".equalsIgnoreCase(bazKaynak)) {
            List<String> numaraList = null;
            if (numaralar != null && !numaralar.isEmpty()) {
                numaraList = Arrays.stream(numaralar.split(","))
                        .map(String::trim) // Her bir değerin başında ve sonunda boşluk varsa temizlenir
                        .collect(Collectors.toList());
            }
            switch (table) {
                case "baz.gsmgorusme":
                    return gsmGorusmeRepository.findCommonBaz(excelFileId, bazKaynak, ortakBazlar, numaraList);
                case "baz.gprs":
                    return internetBaglantiGPRSRepository.findCommonBaz(excelFileId, bazKaynak, ortakBazlar, numaraList);
                case "baz.wap":
                    return internetBaglantiWAPRepository.findCommonBaz(excelFileId, bazKaynak, ortakBazlar, numaraList);
                default:
                    throw new IllegalArgumentException("Geçersiz tablo adı: " + table);
            }
        } else {
            List<String> digerNumaraList = null;
            if (numaralar != null && !numaralar.isEmpty()) {
                digerNumaraList = Arrays.stream(numaralar.split(","))
                        .map(String::trim) // Her bir değerin başında ve sonunda boşluk varsa temizlenir
                        .collect(Collectors.toList());
            }
            switch (table) {
                case "baz.gsmgorusme":
                    return gsmGorusmeRepository.otherFindCommonBaz(excelFileId, bazKaynak, ortakBazlar, digerNumaraList);
                default:
                    throw new IllegalArgumentException("Geçersiz tablo adı: " + table);
            }
        }
    }

    @Transactional
    public List<?> getCommonImei(String table, Long excelFileId, String bazKaynak, String ortak_imei, String numaralar) {
        if ("baz".equalsIgnoreCase(bazKaynak)) {
            List<String> numaraList = null;
            if (numaralar != null && !numaralar.isEmpty()) {
                numaraList = Arrays.stream(numaralar.split(","))
                        .map(String::trim) // Her bir değerin başında ve sonunda boşluk varsa temizlenir
                        .collect(Collectors.toList());
            }
            switch (table) {
                case "baz.gsmgorusme":
                    return gsmGorusmeRepository.findCommonImei(excelFileId, bazKaynak, ortak_imei, numaraList);
                case "baz.gprs":
                    return internetBaglantiGPRSRepository.findCommonImei(excelFileId, bazKaynak, ortak_imei, numaraList);
                case "baz.wap":
                    return internetBaglantiWAPRepository.findCommonImei(excelFileId, bazKaynak, ortak_imei, numaraList);
                default:
                    throw new IllegalArgumentException("Geçersiz tablo adı: " + table);
            }
        } else {
            List<String> digerNumaraList = null;
            if (numaralar != null && !numaralar.isEmpty()) {
                digerNumaraList = Arrays.stream(numaralar.split(","))
                        .map(String::trim) // Her bir değerin başında ve sonunda boşluk varsa temizlenir
                        .collect(Collectors.toList());
            }
            switch (table) {
                case "baz.gsmgorusme":
                    return gsmGorusmeRepository.otherFindCommonImei(excelFileId, bazKaynak, ortak_imei, digerNumaraList);
                default:
                    throw new IllegalArgumentException("Geçersiz tablo adı: " + table);
            }
        }
    }

}
