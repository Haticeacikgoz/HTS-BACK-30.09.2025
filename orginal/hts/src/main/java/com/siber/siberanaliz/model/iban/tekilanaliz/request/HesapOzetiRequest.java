package com.siber.siberanaliz.model.iban.tekilanaliz.request;

import lombok.Data;

import java.util.List;

@Data
public class HesapOzetiRequest {

    private String sicil;
    private String workspaceName;
    private String isleminYonu;
    private String sorgulananKisiTcknVkn;
    private String karsiTarafTcknVkn;
    private String tarih1;
    private String tarih2;
    private List<String> islemTuru;
    private int islemTutariTl;

    private Integer page = 0;
    private Integer size = 100;

}
