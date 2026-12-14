import com.monopond.api.fax.soap.v2.ApiServiceStub;
import com.monopond.api.fax.soap.v2.ApiServiceStub.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.apache.axiom.om.OMAbstractFactory;
import org.apache.axis2.databinding.ADBBean;

/** Print a SOAP request body locally. No client or credentials are needed. */
public class Client {
    private static final String BROADCAST_REF = "broadcast-ref-1";

    public static void main(String[] args) throws Exception {
        System.out.println(preview(args.length == 0 ? "FaxStatus" : args[0]));
    }

    static String preview(String operation) throws Exception {
        ADBBean request = switch (operation) {
            case "FaxStatus" -> statusRequest();
            case "SendFax" -> sendRequest();
            case "PauseFax" -> pauseRequest();
            case "ResumeFax" -> resumeRequest();
            case "StopFax" -> stopRequest();
            default -> throw new IllegalArgumentException(
                    "Choose FaxStatus, SendFax, PauseFax, ResumeFax or StopFax");
        };
        return request.getOMElement(null, OMAbstractFactory.getOMFactory()).toString();
    }

    static FaxStatusRequestE statusRequest() {
        var request = new FaxStatusRequest();
        request.setBroadcastRef(BROADCAST_REF);
        request.setVerbosity(FaxStatusLevel.brief);
        var body = new FaxStatusRequestE();
        body.setFaxStatusRequest(request);
        return body;
    }

    static SendFaxRequestE sendRequest() {
        var document = new ApiFaxDocument();
        document.setFileName("example.txt");
        document.setFileData(Base64.getEncoder().encodeToString("Example fax".getBytes(StandardCharsets.UTF_8)));
        var documents = new Documents_type0();
        documents.addDocument(document);

        var message = new ApiFaxMessage();
        message.setMessageRef("example-1");
        message.setSendTo("REPLACE_WITH_AUTHORIZED_DESTINATION");
        message.setSendFrom("Example");
        message.setResolution(FaxResolution.normal);
        message.setDocuments(documents);
        var messages = new FaxMessages_type1();
        messages.addFaxMessage(message);

        var request = new SendFaxRequest();
        request.setBroadcastRef(BROADCAST_REF);
        request.setFaxMessages(messages);
        var body = new SendFaxRequestE();
        body.setSendFaxRequest(request);
        return body;
    }

    static PauseFaxRequestE pauseRequest() {
        var request = new PauseFaxRequest();
        request.setBroadcastRef(BROADCAST_REF);
        var body = new PauseFaxRequestE();
        body.setPauseFaxRequest(request);
        return body;
    }

    static ResumeFaxRequestE resumeRequest() {
        var request = new ResumeFaxRequest();
        request.setBroadcastRef(BROADCAST_REF);
        var body = new ResumeFaxRequestE();
        body.setResumeFaxRequest(request);
        return body;
    }

    static StopFaxRequestE stopRequest() {
        var request = new StopFaxRequest();
        request.setBroadcastRef(BROADCAST_REF);
        var body = new StopFaxRequestE();
        body.setStopFaxRequest(request);
        return body;
    }

    // These helpers invoke the supplied client. The preview command never calls them.
    public static void sendFaxSample(ApiServiceStub client, String username, String password) throws Exception {
        client.sendFax(username, password, sendRequest());
    }

    public static void faxStatusSample(ApiServiceStub client, String username, String password) throws Exception {
        client.faxStatus(username, password, statusRequest());
    }

    public static void pauseFaxSample(ApiServiceStub client, String username, String password) throws Exception {
        client.pauseFax(username, password, pauseRequest());
    }

    public static void resumeFaxSample(ApiServiceStub client, String username, String password) throws Exception {
        client.resumeFax(username, password, resumeRequest());
    }

    public static void stopFaxSample(ApiServiceStub client, String username, String password) throws Exception {
        client.stopFax(username, password, stopRequest());
    }
}
