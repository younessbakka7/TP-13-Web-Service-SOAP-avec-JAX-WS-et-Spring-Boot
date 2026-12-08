# TP 13 : Web Service SOAP avec JAX-WS et Spring Boot

Ce dépôt contient l'implémentation complète du **TP 13 : Web Service SOAP avec JAX-WS et Spring Boot** (cours *Architecture Microservices : Conception, Déploiement et Orchestration*).

L'objectif de ce TP est de concevoir, exposer et tester un service web **SOAP** de gestion de comptes bancaires avec **Spring Boot 3.2.5**, **Apache CXF 4.0.2 (JAX-WS)**, **Spring Data JPA**, **JAXB**, **Lombok** et une base de données **H2** en mémoire.

---

## Architecture et Fonctionnement

```mermaid
flowchart LR
    Client["Client SOAP / SoapUI / curl"] -->|"HTTP POST /services/ws\nGET /services/ws?wsdl"| CXF["Apache CXF Endpoint\n(/services/ws)"]
    CXF -->|"JAX-WS + JAXB"| WS["CompteSoapService\n(@WebService BanqueWS)"]
    WS -->|"Spring Data JPA"| Repo["CompteRepository"]
    Repo -->|"JDBC"| H2[("H2 Database\njdbc:h2:mem:testdb")]
    Browser["Navigateur"] -->|"HTTP GET /h2-console"| H2Console["Console H2 (:8082)"]
```

### Opérations SOAP exposées (`BanqueWS`)

| Opération (`@WebMethod`) | Paramètres (`@WebParam`) | Type de retour | Description |
| :--- | :--- | :--- | :--- |
| `getComptes` | — | `List<Compte>` | Retourne la liste de tous les comptes bancaires |
| `getCompteById` | `id` (`Long`) | `Compte` | Recherche un compte par son identifiant (ou `null` s'il n'existe pas) |
| `createCompte` | `solde` (`double`), `type` (`TypeCompte`) | `Compte` | Crée et persiste un compte (`COURANT` ou `EPARGNE`) avec la date courante |
| `deleteCompte` | `id` (`Long`) | `boolean` | Supprime le compte correspondant et retourne `true` si supprimé, sinon `false` |

---

## Structure du Projet

```text
TP-13-Web-Service-SOAP-avec-JAX-WS-et-Spring-Boot/
├── src/
│   ├── main/
│   │   ├── java/com/example/demo/
│   │   │   ├── config/
│   │   │   │   └── CxfConfig.java             # Publication de l'endpoint CXF (/ws)
│   │   │   ├── entities/
│   │   │   │   ├── Compte.java                # Entité JPA + annotations JAXB (@XmlRootElement)
│   │   │   │   └── TypeCompte.java            # Enumération COURANT, EPARGNE
│   │   │   ├── repositories/
│   │   │   │   └── CompteRepository.java      # Interface JpaRepository<Compte, Long>
│   │   │   ├── ws/
│   │   │   │   └── CompteSoapService.java     # Service SOAP @WebService(serviceName = "BanqueWS")
│   │   │   └── DemoApplication.java           # Classe principale Spring Boot
│   │   └── resources/
│   │       └── application.properties         # Configuration port 8082, H2 et console H2
│   └── test/
│       └── java/com/example/demo/
│           ├── DemoApplicationTests.java      # Vérification du chargement du contexte Spring
│           └── SoapServiceTest.java           # Tests d'intégration WSDL & opérations SOAP HTTP
├── .gitignore
├── pom.xml
└── README.md
```

---

## Compilation, Tests et Exécution

### 1. Prérequis
- **Java 17+** (JDK 17 / Java 20 recommandé)
- **Apache Maven 3.9+**

### 2. Exécution des tests unitaires et d'intégration SOAP

```bash
mvn test
```

Résultat observé :

```text
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in com.example.demo.DemoApplicationTests
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0 -- in com.example.demo.SoapServiceTest
[INFO]
[INFO] Results:
[INFO]
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
[INFO]
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
```

### 3. Packaging et lancement de l'application

```bash
mvn package -DskipTests
java -jar target/demo-0.0.1-SNAPSHOT.jar
```

Logs de démarrage confirmant l'exposition du service SOAP et de la console H2 :

```text
H2 console available at '/h2-console'. Database available at 'jdbc:h2:mem:testdb'
Creating Service {http://ws.demo.example.com/}BanqueWS from class com.example.demo.ws.CompteSoapService
Setting the server's publish address to be /ws
Tomcat started on port 8082 (http) with context path ''
Started DemoApplication in 17.292 seconds
```

---

## Tests des Endpoints SOAP et Console H2

### 1. Récupération du WSDL
Le descripteur WSDL généré automatiquement par Apache CXF est accessible sur :
- `http://localhost:8082/services/ws?wsdl`

### 2. Requêtes et réponses SOAP observées

#### Création d'un compte (`createCompte`)
Requête :
```xml
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:ws="http://ws.demo.example.com/">
   <soapenv:Header/>
   <soapenv:Body>
      <ws:createCompte>
         <solde>4000</solde>
         <type>COURANT</type>
      </ws:createCompte>
   </soapenv:Body>
</soapenv:Envelope>
```
Réponse :
```xml
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
   <soap:Body>
      <ns2:createCompteResponse xmlns:ns2="http://ws.demo.example.com/">
         <return>
            <id>1</id>
            <solde>4000.0</solde>
            <dateCreation>2026-12-08T16:43:13.121+01:00</dateCreation>
            <type>COURANT</type>
         </return>
      </ns2:createCompteResponse>
   </soap:Body>
</soap:Envelope>
```

#### Liste des comptes (`getComptes`)
Requête :
```xml
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:ws="http://ws.demo.example.com/">
   <soapenv:Header/>
   <soapenv:Body>
      <ws:getComptes/>
   </soapenv:Body>
</soapenv:Envelope>
```
Réponse :
```xml
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
   <soap:Body>
      <ns2:getComptesResponse xmlns:ns2="http://ws.demo.example.com/">
         <return>
            <id>1</id>
            <solde>4000.0</solde>
            <dateCreation>2026-12-08T00:00:00+01:00</dateCreation>
            <type>COURANT</type>
         </return>
         <return>
            <id>2</id>
            <solde>8500.0</solde>
            <dateCreation>2026-12-08T00:00:00+01:00</dateCreation>
            <type>EPARGNE</type>
         </return>
      </ns2:getComptesResponse>
   </soap:Body>
</soap:Envelope>
```

#### Recherche par identifiant (`getCompteById`)
```xml
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
   <soap:Body>
      <ns2:getCompteByIdResponse xmlns:ns2="http://ws.demo.example.com/">
         <return>
            <id>1</id>
            <solde>4000.0</solde>
            <dateCreation>2026-12-08T00:00:00+01:00</dateCreation>
            <type>COURANT</type>
         </return>
      </ns2:getCompteByIdResponse>
   </soap:Body>
</soap:Envelope>
```

#### Suppression d'un compte (`deleteCompte`)
```xml
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
   <soap:Body>
      <ns2:deleteCompteResponse xmlns:ns2="http://ws.demo.example.com/">
         <return>true</return>
      </ns2:deleteCompteResponse>
   </soap:Body>
</soap:Envelope>
```

### 3. Test avec SoapUI
1. Ouvrir **SoapUI** et sélectionner `File > New SOAP Project`.
2. Nommer le projet (ex. `TestBanqueSOAP`) et renseigner l'URL WSDL : `http://localhost:8082/services/ws?wsdl`.
3. Tester les opérations générées : `createCompte`, `getComptes`, `getCompteById` et `deleteCompte`.

### 4. Accès à la Console H2
1. Accéder à `http://localhost:8082/h2-console`.
2. Renseigner les paramètres de connexion :
   - **JDBC URL** : `jdbc:h2:mem:testdb`
   - **User Name** : `sa`
   - **Password** : *(laisser vide)*
3. Cliquer sur **Connect** pour consulter la table `COMPTE`.
