package net.studio64.player;

/** The few texts the Java side shows itself (the pages translate everything else). */
final class Strings {
    static final int BACK_EXIT = 0, REMOTE_FAIL = 1;

    // language code -> { BACK_EXIT, REMOTE_FAIL }  (%1 = address, %2 = error)
    private static final String[][] T = {
        {"pt", "Toque Voltar de novo para sair",
               "Não deu para abrir %1 (%2). O PC está na mesma rede e o Studio 64 foi iniciado com HOST=0.0.0.0?"},
        {"en", "Press Back again to exit",
               "Could not open %1 (%2). Is the PC on the same network, and was Studio 64 started with HOST=0.0.0.0?"},
        {"es", "Pulsa Atrás otra vez para salir",
               "No se pudo abrir %1 (%2). ¿El PC está en la misma red y Studio 64 se inició con HOST=0.0.0.0?"},
        {"fr", "Appuyez encore sur Retour pour quitter",
               "Impossible d'ouvrir %1 (%2). Le PC est-il sur le même réseau et Studio 64 a-t-il été lancé avec HOST=0.0.0.0 ?"},
        {"de", "Zum Beenden erneut Zurück drücken",
               "%1 konnte nicht geöffnet werden (%2). Ist der PC im selben Netzwerk und wurde Studio 64 mit HOST=0.0.0.0 gestartet?"},
        {"it", "Premi di nuovo Indietro per uscire",
               "Impossibile aprire %1 (%2). Il PC è sulla stessa rete e Studio 64 è stato avviato con HOST=0.0.0.0?"},
        {"ru", "Нажмите «Назад» ещё раз, чтобы выйти",
               "Не удалось открыть %1 (%2). ПК в той же сети, и Studio 64 запущен с HOST=0.0.0.0?"},
        {"ja", "もう一度「戻る」を押すと終了します",
               "%1 を開けませんでした（%2）。PC は同じネットワークにありますか？Studio 64 は HOST=0.0.0.0 で起動しましたか？"},
        {"zh", "再按一次返回键退出",
               "无法打开 %1（%2）。电脑是否在同一网络中，Studio 64 是否用 HOST=0.0.0.0 启动？"},
        {"ko", "종료하려면 뒤로 버튼을 한 번 더 누르세요",
               "%1을(를) 열 수 없습니다 (%2). PC가 같은 네트워크에 있고 Studio 64를 HOST=0.0.0.0으로 실행했나요?"},
    };

    static String get(String lang, int key) {
        String l = lang == null ? "" : lang.toLowerCase(java.util.Locale.ROOT);
        int dash = l.indexOf('-');
        if (dash > 0) l = l.substring(0, dash);
        for (String[] row : T) if (row[0].equals(l)) return row[key + 1];
        return T[1][key + 1]; // English
    }

    private Strings() { }
}
