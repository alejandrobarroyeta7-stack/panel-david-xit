package com.david.xit;

interface IRemoteFileService {
    void destroy();
    boolean copyFile(String srcPath, String dstPath);
}
