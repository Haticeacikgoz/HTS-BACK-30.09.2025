package com.siber.siberanaliz.model.iban.dto;

import com.siber.siberanaliz.model.iban.tekilanaliz.HesapOzetiModel;

import java.util.List;


public class HesapOzetiResponseTotalDTO {

    private List<HesapOzetiModel> data;
    private int totalPages;
    private long totalDataCount;

    // Constructor
    public HesapOzetiResponseTotalDTO(List<HesapOzetiModel> data, int totalPages, long totalDataCount) {
        this.data = data;
        this.totalPages = totalPages;
        this.totalDataCount = totalDataCount;
    }

    // Getters ve Setters
    public List<HesapOzetiModel> getData() {
        return data;
    }

    public void setData(List<HesapOzetiModel> data) {
        this.data = data;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }

    public long getTotalDataCount() {
        return totalDataCount;
    }

    public void setTotalDataCount(long totalDataCount) {
        this.totalDataCount = totalDataCount;
    }

}
