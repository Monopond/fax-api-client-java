# Monopond Fax API client for Java

The Axis2 client sends SOAP v2.1 requests using the original
`com.monopond.api.fax.soap.v2` Java types. It supports sending, status lookups,
pause, resume and stop. Document management, preview and some newer optional fields in
the [published WSDL](https://faxapi.monopond.com/api/fax/v2.1?wsdl) are outside this stub.

[Example code](prod/Client.java) · [Request and response reference](docs/reference.md) · [Bundled WSDL](prod/prod/prod.wsdl)

## Build and preview requests

Use JDK 17 or newer and Maven 3.9+. From the repository root, run

```sh
mvn clean package
mvn -q test-compile exec:java
mvn -q test-compile exec:java -Dexec.args=SendFax
```

The preview command prints one XML body. It never creates a client or reads credentials.
With no argument it prints a status request for `broadcast-ref-1`. Try these case-sensitive
operation names with `-Dexec.args`.

| Preview | Method used by an application | Request wrapper |
| --- | --- | --- |
| `FaxStatus` | `faxStatus` | `FaxStatusRequestE` |
| `SendFax` | `sendFax` | `SendFaxRequestE` |
| `PauseFax` | `pauseFax` | `PauseFaxRequestE` |
| `ResumeFax` | `resumeFax` | `ResumeFaxRequestE` |
| `StopFax` | `stopFax` | `StopFaxRequestE` |

Maven downloads dependencies and plugins on first use. After caching them, add `-o`
to run offline. The tests validate all five request bodies against the bundled schema
and use a loopback server for SOAP status responses. No account is needed.

## Use the client in a Maven project

Run `mvn install` to install the client locally. Add this dependency to your application
so Maven includes the Axis2 runtime libraries. The example class stays out of the JAR.

```xml
<dependency>
  <groupId>com.monopond</groupId>
  <artifactId>fax-api-client-java</artifactId>
  <version>2.1-SNAPSHOT</version>
</dependency>
```

### Look up one message

`new ApiServiceStub()` targets **production** at `https://faxapi.monopond.com/api/fax/v2.1`.
For a test account use the separate HTTPS address supplied for that account.
Pass the SOAP address without `?wsdl`. The `api.monopond.com` XML namespace
identifies elements in the message.

This example performs a **real lookup when called**. Pass a trusted endpoint and an
existing message reference. Load your Fax API credentials from the environment or a
secret store. The generated request lives inside an element wrapper ending in `E`.

```java
import com.monopond.api.fax.soap.v2.ApiServiceStub;
import com.monopond.api.fax.soap.v2.ApiServiceStub.*;

class StatusLookup {
    static FaxStatusResponse lookup(String endpoint, String messageRef) throws Exception {
        String username = System.getenv("MONOPOND_USERNAME");
        String password = System.getenv("MONOPOND_PASSWORD");
        if (endpoint == null || !endpoint.startsWith("https://") ||
                messageRef == null || messageRef.isBlank() ||
                username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Supply an HTTPS endpoint, message reference and credentials.");
        }

        var request = new FaxStatusRequest();
        request.setMessageRef(messageRef);
        request.setVerbosity(FaxStatusLevel.results);
        var body = new FaxStatusRequestE();
        body.setFaxStatusRequest(request);

        var client = new ApiServiceStub(endpoint);
        try {
            return client.faxStatus(username, password, body).getFaxStatusResponse();
        } finally {
            client.cleanup();
        }
    }
}
```

**Before sending**, choose an authorized destination and save a unique message reference.
Sending can incur charges. If a submission times out, check the original reference
before resubmitting. The `*Sample` methods in [Client.java](prod/Client.java) call the
supplied service directly. Use the preview command to inspect their requests offline.

The original Ant project is historical. Use the Maven build and the
[reference](docs/reference.md) for the current examples.
