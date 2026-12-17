package org.acme.wallmanager.cli;

/** Implementada somente no build com -Pgui. */
public interface GuiLauncher {
    void open() throws Exception;
}
