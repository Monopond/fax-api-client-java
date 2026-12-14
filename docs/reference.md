# Java request and response reference

[Setup and previews](../README.md) · [Request builders](../prod/Client.java) · [SOAP contract](../prod/prod/prod.wsdl)

## Sending a document

`Client.sendRequest()` builds one message for a placeholder destination. To adapt it
for a file, use the original filename including extension and Base64 encode its bytes
once. For example, `document.setFileData(Base64.getEncoder().encodeToString(Files.readAllBytes(path)))`
uses `java.util.Base64` and `java.nio.file.Files`.

Use a new `MessageRef` for each destination. A `SendRef` identifies one submission
and a `BroadcastRef` can group multiple submissions. Save these references before
calling the service.

| Generated type | Purpose |
| --- | --- |
| `ApiFaxDocument` | Filename, Base64 data and document order |
| `Documents_type0` | Documents specific to one `ApiFaxMessage` |
| `Documents_type1` | Shared documents on a `SendFaxRequest` |
| `FaxMessages_type1` | Outgoing messages |
| `FaxMessages_type0` | Returned message statuses |

### Shared documents

For a batch, attach shared documents once to the request. Give each recipient a
separate message. Import the same stub types as the [lookup example](../README.md#look-up-one-message).
This method constructs the wrapper without calling the service.

```java
static SendFaxRequestE batch(ApiFaxDocument document, String sendRef, String[] destinations) {
    var documents = new Documents_type1();
    documents.addDocument(document);
    var messages = new FaxMessages_type1();
    for (String destination : destinations) {
        var message = new ApiFaxMessage();
        message.setMessageRef(java.util.UUID.randomUUID().toString());
        message.setSendTo(destination);
        messages.addFaxMessage(message);
    }

    var request = new SendFaxRequest();
    request.setSendRef(sendRef);
    request.setDocuments(documents);
    request.setFaxMessages(messages);
    var body = new SendFaxRequestE();
    body.setSendFaxRequest(request);
    return body;
}
```

Pass at least one destination. Rebuilding the batch generates new message references.
To submit an authorized batch, the invocation is `client.sendFax(username, password, body)`.

### Request and message options

Set shared defaults on the request and recipient-specific values on a message.

| Field | Meaning |
| --- | --- |
| `SendFrom` | Sender identification |
| `Resolution` | `FaxResolution.normal` or `FaxResolution.fine` |
| `ScheduledStartTime` | ISO 8601 string with an offset, such as `2030-04-15T09:00:00+08:00` |
| `Retries`, `BusyRetries` | Service-side retry settings, subject to account limits |
| `HeaderFormat` | Printed header with placeholders for the sender, destination and date |
| `Blocklists` | Confirm account support before relying on these options |

Header tokens include sender `%from%`, destination `%to%`, weekday `%a` or `%A`,
month `%b`, `%B` or `%m`, day `%d`, year `%y` or `%Y`, time `%H:%M:%S`,
12-hour time `%I:%M %p` and literal percent `%%`.

## Status and control

Supply a nonblank `MessageRef`, `SendRef` or `BroadcastRef` for status, pause, resume
and stop operations. A broadcast selector can affect multiple submissions.
Use `setMessageRef` on a new request to select a single message.
The builders in [Client.java](../prod/Client.java) show how to wrap each request.

| `FaxStatusLevel` | Returned data |
| --- | --- |
| `brief` | Status and result totals |
| `send` | Totals and individual message statuses |
| `details` | Message settings such as the sender, resolution and header |
| `results` | Attempt history and errors |
| `all` | Both details and results |

Use `getFaxStatusTotals()` and `getFaxResultsTotals()` for counts.
For individual messages, check that `getFaxMessages()` is present before calling
`getFaxMessage()` on it. A message can be queued without any attempts.
Where present, `message.getFaxResults().getFaxResult()` returns the attempts.
Each can include a result, error, cost, page count, duration and timestamps.
`FaxUserStatus.done` means processing finished. Inspect the delivery result
(`FaxResult.success`, `FaxResult.blocked` or `FaxResult.failed`) separately.

## Errors

Handle checked SOAP faults for invalid arguments, missing messages, document content
and server errors. Transport failures may leave the outcome of a submission unknown.
The following are individual delivery errors reported through the status response.

| Value | Error Name |
| --- | --- |
| **DOCUMENT_EXCEEDS_PAGE_LIMIT** | Document exceeds page limit |
| **DOCUMENT_UNSUPPORTED** | Unsupported document type |
| **DOCUMENT_FAILED_CONVERSION** | Document failed conversion |
| **FUNDS_INSUFFICIENT** | Insufficient funds |
| **FUNDS_FAILED** | Failed to transfer funds |
| **BLOCK_ACCOUNT** | Number cannot be sent from this account |
| **BLOCK_GLOBAL** | Number found in the Global blocklist |
| **BLOCK_SMART** | Number found in the Smart blocklist |
| **BLOCK_DNCR** | Number found in the DNCR blocklist |
| **BLOCK_FPS** | Number found in the FPS blocklist |
| **BLOCK_CUSTOM** | Number found in a user specified blocklist |
| **FAX_NEGOTIATION_FAILED** | Negotiation failed |
| **FAX_EARLY_HANGUP** | Early hang-up on call |
| **FAX_INCOMPATIBLE_MACHINE** | Incompatible fax machine |
| **FAX_BUSY** | Phone number busy |
| **FAX_NUMBER_UNOBTAINABLE** | Number unobtainable |
| **FAX_SENDING_FAILED** | Sending fax failed |
| **FAX_CANCELLED** | Cancelled |
| **FAX_NO_ANSWER** | No answer |
| **FAX_UNKNOWN** | Unknown fax error |
