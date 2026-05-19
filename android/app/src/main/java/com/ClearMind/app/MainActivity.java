package com.ClearMind.app;


import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        // Enregistre le plugin natif personnalisé
        registerPlugin(PDFDownloaderPlugin.class);

        super.onCreate(savedInstanceState);
    }
}
