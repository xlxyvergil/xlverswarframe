package com.xlxyvergil.xlverswarframe.contract;

/** Client main thread only; implementation and event registration are client-side only. */
public interface ClientService {
    /** Send only an open-menu request for the local player, never an arbitrary item stack. */
    void requestOpen();

    /** Cancel drag preview without saving or sending an open request. */
    void cancelDrag();
}
