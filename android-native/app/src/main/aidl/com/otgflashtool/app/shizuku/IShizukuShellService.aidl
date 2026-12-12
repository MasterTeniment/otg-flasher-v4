package com.otgflashtool.app.shizuku;

interface IShizukuShellService {
    void destroy() = 16777114;
    String runShell(String script, long timeoutSec) = 1;
    int getUid() = 2;
}
