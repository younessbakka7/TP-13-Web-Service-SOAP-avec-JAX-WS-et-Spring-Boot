package com.example.demo;

import com.example.demo.repositories.CompteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SoapServiceTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private CompteRepository compteRepository;

    @BeforeEach
    void setUp() {
        compteRepository.deleteAll();
    }

    private String soapEndpointUrl() {
        return "http://localhost:" + port + "/services/ws";
    }

    private ResponseEntity<String> postSoap(String bodyXml) {
        String envelope = """
                <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:ws="http://ws.demo.example.com/">
                   <soapenv:Header/>
                   <soapenv:Body>
                      %s
                   </soapenv:Body>
                </soapenv:Envelope>
                """.formatted(bodyXml);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_XML);
        HttpEntity<String> request = new HttpEntity<>(envelope, headers);
        return restTemplate.postForEntity(soapEndpointUrl(), request, String.class);
    }

    @Test
    void wsdlIsAccessible() {
        ResponseEntity<String> response = restTemplate.getForEntity(soapEndpointUrl() + "?wsdl", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("BanqueWS");
        assertThat(response.getBody()).contains("getComptes");
        assertThat(response.getBody()).contains("getCompteById");
        assertThat(response.getBody()).contains("createCompte");
        assertThat(response.getBody()).contains("deleteCompte");
    }

    @Test
    void createGetAndDeleteCompteViaSoap() {
        ResponseEntity<String> createResp = postSoap("""
                <ws:createCompte>
                   <solde>4000</solde>
                   <type>COURANT</type>
                </ws:createCompte>
                """);
        assertThat(createResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(createResp.getBody()).contains("<solde>4000.0</solde>");
        assertThat(createResp.getBody()).contains("<type>COURANT</type>");

        Matcher idMatcher = Pattern.compile("<id>(\\d+)</id>").matcher(createResp.getBody());
        assertThat(idMatcher.find()).isTrue();
        String createdId = idMatcher.group(1);

        ResponseEntity<String> listResp = postSoap("<ws:getComptes/>");
        assertThat(listResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(listResp.getBody()).contains("<id>" + createdId + "</id>");
        assertThat(listResp.getBody()).contains("<solde>4000.0</solde>");

        ResponseEntity<String> getByIdResp = postSoap("""
                <ws:getCompteById>
                   <id>%s</id>
                </ws:getCompteById>
                """.formatted(createdId));
        assertThat(getByIdResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getByIdResp.getBody()).contains("<id>" + createdId + "</id>");
        assertThat(getByIdResp.getBody()).contains("<type>COURANT</type>");

        ResponseEntity<String> deleteResp = postSoap("""
                <ws:deleteCompte>
                   <id>%s</id>
                </ws:deleteCompte>
                """.formatted(createdId));
        assertThat(deleteResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(deleteResp.getBody()).contains("<return>true</return>");

        ResponseEntity<String> deleteMissingResp = postSoap("""
                <ws:deleteCompte>
                   <id>%s</id>
                </ws:deleteCompte>
                """.formatted(createdId));
        assertThat(deleteMissingResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(deleteMissingResp.getBody()).contains("<return>false</return>");
    }
}
