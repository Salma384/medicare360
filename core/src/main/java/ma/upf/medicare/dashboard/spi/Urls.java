package ma.upf.medicare.dashboard.spi;

final class Urls {

    private Urls() {
    }

    static String sansSlashFinal(String url) {
        int fin = url.length();
        while (fin > 0 && url.charAt(fin - 1) == '/') {
            fin--;
        }
        return url.substring(0, fin);
    }
}
