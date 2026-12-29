package ma.upf.medicare.mutuelle;

import jakarta.xml.ws.Endpoint;

public class MutuelleSoapApplication {
    public static void main(String[] args) {
        String url = System.getProperty("mutuelle.soap.url", "http://0.0.0.0:8085/ws/mutuelle");
        Endpoint.publish(url, new MutuelleSoapServiceImpl());
        System.out.println("Mutuelle SOAP Service published at " + url + "?wsdl");
    }
}
