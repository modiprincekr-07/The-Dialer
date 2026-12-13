package com.modiprincekr.thedialer.ghost.shell;

interface IUserService {
    String runCommand(String command) = 1;
    void destroy() = 16777114;
}
