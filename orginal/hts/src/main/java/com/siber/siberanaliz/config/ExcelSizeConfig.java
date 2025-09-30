package com.siber.siberanaliz.config;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;
import org.apache.poi.util.IOUtils;

@Configuration
public class ExcelSizeConfig {

    @PostConstruct
    public void init() {
        // Set a higher max length for byte arrays
        IOUtils.setByteArrayMaxOverride(2000000000); // 200MB
    }
}
