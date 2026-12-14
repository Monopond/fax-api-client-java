import com.monopond.api.fax.soap.v2.ApiServiceStub;
import com.monopond.api.fax.soap.v2.ApiServiceStub.FaxStatusRequest;
import com.monopond.api.fax.soap.v2.ApiServiceStub.FaxStatusRequestE;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.StringReader;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.LinkedBlockingQueue;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.SchemaFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ApiServiceStubTest {
    private static final String NAMESPACE = "https://api.monopond.com/fax/soap/v2.1";
    private static final String WSSE =
            "http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-secext-1.0.xsd";

    @Test
    void offlineExamplesMatchThePublishedSchema() throws Exception {
        assertEquals("broadcast-ref-1", Client.statusRequest().getFaxStatusRequest().getBroadcastRef());
        var wsdl = DocumentBuilderFactory.newNSInstance().newDocumentBuilder()
                .parse(new File("prod/prod/prod.wsdl"));
        var schema = SchemaFactory.newInstance("http://www.w3.org/2001/XMLSchema")
                .newSchema(new DOMSource(wsdl.getElementsByTagNameNS(
                        "http://www.w3.org/2001/XMLSchema", "schema").item(0)));
        for (String operation : new String[] {"FaxStatus", "SendFax", "PauseFax", "ResumeFax", "StopFax"}) {
            var body = Client.preview(operation);
            var root = DocumentBuilderFactory.newNSInstance().newDocumentBuilder()
                    .parse(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8))).getDocumentElement();
            assertEquals(operation + "Request", root.getLocalName());
            if (!operation.equals("SendFax")) {
                assertEquals("broadcast-ref-1", root.getElementsByTagName("BroadcastRef").item(0).getTextContent());
            }
            schema.newValidator().validate(new StreamSource(new StringReader(body)));
        }
        assertThrows(IllegalArgumentException.class, () -> Client.preview("Invalid"));
    }

    @Test
    void productionAddress() throws Exception {
        var client = new ApiServiceStub();
        try {
            assertEquals("https://faxapi.monopond.com/api/fax/v2.1",
                    client._getServiceClient().getOptions().getTo().getAddress());
        } finally {
            client.cleanup();
        }
    }

    @Test
    void statusUsesOnlyTheCurrentTokenAndReadsTheResponse() throws Exception {
        var requests = new LinkedBlockingQueue<byte[]>();
        var actions = new LinkedBlockingQueue<String>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/soap", exchange -> {
            requests.add(exchange.getRequestBody().readAllBytes());
            actions.add(String.valueOf(exchange.getRequestHeaders().getFirst("SOAPAction")));
            var response = ("""
                    <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/">
                      <s:Body><f:FaxStatusResponse xmlns:f="%s">
                        <FaxStatusTotals done="7"/>
                      </f:FaxStatusResponse></s:Body>
                    </s:Envelope>
                    """).formatted(NAMESPACE).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/xml; charset=UTF-8");
            exchange.sendResponseHeaders(200, response.length);
            try (var out = exchange.getResponseBody()) {
                out.write(response);
            }
        });
        server.start();
        try {
            var client = new ApiServiceStub("http://127.0.0.1:" + server.getAddress().getPort() + "/soap");
            try {
                for (String user : new String[] {"first", "second"}) {
                    var request = new FaxStatusRequest();
                    request.setMessageRef("example&1");
                    var wrapper = new FaxStatusRequestE();
                    wrapper.setFaxStatusRequest(request);
                    var response = client.faxStatus(user, "dummy<&", wrapper);
                    assertEquals(7, response.getFaxStatusResponse().getFaxStatusTotals().getDone());
                    var xml = DocumentBuilderFactory.newNSInstance().newDocumentBuilder()
                            .parse(new ByteArrayInputStream(requests.remove()));
                    assertEquals("\"\"", actions.remove());
                    assertEquals(1, xml.getElementsByTagNameNS(NAMESPACE, "FaxStatusRequest").getLength());
                    assertEquals("example&1", xml.getElementsByTagNameNS("", "MessageRef").item(0).getTextContent());
                    assertEquals(1, xml.getElementsByTagNameNS(WSSE, "Security").getLength());
                    assertEquals(user, xml.getElementsByTagNameNS(WSSE, "Username").item(0).getTextContent());
                    assertEquals("dummy<&", xml.getElementsByTagNameNS(WSSE, "Password").item(0).getTextContent());
                }
            } finally {
                client.cleanup();
            }
        } finally {
            server.stop(0);
        }
    }
}
