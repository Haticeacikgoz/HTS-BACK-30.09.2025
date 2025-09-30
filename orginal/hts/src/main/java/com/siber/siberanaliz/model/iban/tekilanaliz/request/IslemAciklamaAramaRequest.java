package com.siber.siberanaliz.model.iban.tekilanaliz.request;

import lombok.Data;

import java.util.List;

@Data
public class IslemAciklamaAramaRequest {

    private List<String> keywords;
    private String sicil;
    private String workspaceName;
    private String sorgulananKisiTcknVkn;

}