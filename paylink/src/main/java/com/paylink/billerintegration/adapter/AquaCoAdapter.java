package com.paylink.billerintegration.adapter;

import com.paylink.payment.application.port.out.BillerOutcome;
import com.paylink.payment.application.port.out.BillerPaymentCommand;
import com.paylink.payment.application.port.out.BillerPaymentResult;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

@Component
public class AquaCoAdapter implements BillerAdapter {
    private final RestClient client;
    private final String url;

    public AquaCoAdapter(RestClient.Builder builder,
                         @Value("${paylink.billers.aquaco-url:http://aquaco:8092}") String url) {
        this.client = builder.build();
        this.url = url;
    }

    @Override
    public String billerCode() {
        return "AQUACO";
    }

    @Override
    public BillerPaymentResult submit(BillerPaymentCommand command) {
        String xml = "<PaymentRequest><ClientReference>" + escapeXml(command.paymentReference())
                + "</ClientReference><Service>" + escapeXml(command.serviceCode())
                + "</Service><PaidAmount>" + command.amount().toPlainString()
                + "</PaidAmount></PaymentRequest>";
        try {
            String response = client.post().uri(url + "/soap")
                    .contentType(MediaType.APPLICATION_XML).body(xml).retrieve().body(String.class);
            return parse(response, command.paymentReference());
        } catch (Exception exception) {
            return new BillerPaymentResult(BillerOutcome.UNKNOWN, command.paymentReference(),
                    "AQUACO_ERROR", "AquaCo response could not be confirmed");
        }
    }

    @Override
    public BillerPaymentResult inquire(String reference) {
        try {
            String response = client.get().uri(url + "/soap/status/" + reference)
                    .retrieve().body(String.class);
            return parse(response, reference);
        } catch (Exception exception) {
            return new BillerPaymentResult(BillerOutcome.UNKNOWN, reference,
                    "AQUACO_INQUIRY_ERROR", "AquaCo inquiry could not be confirmed");
        }
    }

    @Override public BillInquiryResult inquireBill(String customerInput, String serviceCode) {
        String response = client.get().uri(url + "/soap/inquiry?customerReference={ref}&serviceCode={service}", customerInput, serviceCode).retrieve().body(String.class);
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            Document doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(response.getBytes(StandardCharsets.UTF_8)));
            Element root = doc.getDocumentElement();
            return new BillInquiryResult(new java.math.BigDecimal(childText(root, "DueAmount")), childText(root, "BillReference"), childText(root, "Description"));
        } catch (Exception ex) { throw new IllegalStateException("AquaCo bill inquiry failed", ex); }
    }

    static BillerPaymentResult parse(String xml, String reference) {
        if (xml == null || xml.isBlank()) {
            return new BillerPaymentResult(BillerOutcome.UNKNOWN, reference,
                    "EMPTY_RESPONSE", "Empty AquaCo response");
        }
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            Document document = factory.newDocumentBuilder().parse(
                    new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
            Element root = document.getDocumentElement();
            String status = childText(root, "status").toUpperCase(java.util.Locale.ROOT);
            String code = childText(root, "reasonCode");
            String message = childText(root, "reasonMessage");
            String billerReference = childText(root, "billerReference");
            if (billerReference.isBlank()) billerReference = reference;
            return switch (status) {
                case "SUCCESS", "PAID", "COMPLETED" ->
                        new BillerPaymentResult(BillerOutcome.SUCCESS, billerReference, code, message);
                case "FAILED", "REJECTED" ->
                        new BillerPaymentResult(BillerOutcome.FAILED, billerReference,
                                code.isBlank() ? "AQUACO_REJECTED" : code,
                                message.isBlank() ? "AquaCo rejected payment" : message);
                case "PENDING", "ACCEPTED" ->
                        new BillerPaymentResult(BillerOutcome.PENDING, billerReference, code, message);
                default -> new BillerPaymentResult(BillerOutcome.UNKNOWN, billerReference,
                        "AQUACO_UNKNOWN", "Unrecognized AquaCo response status");
            };
        } catch (Exception exception) {
            return new BillerPaymentResult(BillerOutcome.UNKNOWN, reference,
                    "AQUACO_INVALID_RESPONSE", "AquaCo returned an invalid XML response");
        }
    }

    private static String childText(Element parent, String name) {
        var nodes = parent.getElementsByTagName(name);
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().trim();
    }

    private static String escapeXml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;");
    }
}
