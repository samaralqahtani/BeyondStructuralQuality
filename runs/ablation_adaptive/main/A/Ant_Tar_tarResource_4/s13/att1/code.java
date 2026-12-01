protected void tarResource(Resource r, TarOutputStream tOut, String vPath, TarFileSet tarFileSet) throws IOException {
    if (!r.isExists()) {
        return;
    }

    vPath = processTarFileSet(tarFileSet, vPath);
    vPath = processDirectory(r, vPath);
    vPath = processLongFileMode(vPath);

    TarEntry te = createTarEntry(r, vPath, tarFileSet);
    writeTarEntry(r, tOut, te);
}

private String processTarFileSet(TarFileSet tarFileSet, String vPath) {
    if (tarFileSet != null) {
        vPath = updateVPath(tarFileSet, vPath);
        if (vPath.startsWith("/") && !tarFileSet.getPreserveLeadingSlashes()) {
            vPath = removeLeadingSlash(vPath);
        }
    }
    return vPath;
}

private String updateVPath(TarFileSet tarFileSet, String vPath) {
    String fullpath = tarFileSet.getFullpath(this.getProject());
    if (fullpath.length() > 0) {
        vPath = fullpath;
    } else {
        vPath = addPrefixToVPath(tarFileSet, vPath);
    }
    return vPath;
}

private String addPrefixToVPath(TarFileSet tarFileSet, String vPath) {
    String prefix = tarFileSet.getPrefix(this.getProject());
    if (prefix.length() > 0 && !prefix.endsWith("/")) {
        prefix = prefix + "/";
    }
    return prefix + vPath;
}

private String removeLeadingSlash(String vPath) {
    int l = vPath.length();
    if (l > 1) {
        vPath = vPath.substring(1, l);
    }
    return vPath;
}

private String processDirectory(Resource r, String vPath) {
    if (r.isDirectory() && !vPath.endsWith("/")) {
        vPath += "/";
    }
    return vPath;
}

private String processLongFileMode(String vPath) {
    if (vPath.length() >= TarConstants.NAMELEN) {
        vPath = handleLongFileMode(vPath);
    }
    return vPath;
}

private TarEntry createTarEntry(Resource r, String vPath, TarFileSet tarFileSet) {
    TarEntry te = new TarEntry(vPath, tarFileSet != null && tarFileSet.getPreserveLeadingSlashes());
    te.setModTime(r.getLastModified());
    setTarEntryPermissions(r, te, tarFileSet);
    return te;
}

private void setTarEntryPermissions(Resource r, TarEntry te, TarFileSet tarFileSet) {
    if (r instanceof ArchiveResource) {
        setArchiveResourcePermissions((ArchiveResource) r, te);
    }

    if (!r.isDirectory()) {
        setFilePermissions(r, te, tarFileSet);
    } else if (tarFileSet != null && tarFileSet.hasDirModeBeenSet()) {
        te.setMode(tarFileSet.getDirMode(this.getProject()));
    }

    if (tarFileSet != null) {
        setUserGroupPermissions(te, tarFileSet);
    }
}

private void setArchiveResourcePermissions(ArchiveResource ar, TarEntry te) {
    te.setMode(ar.getMode());
    if (ar instanceof TarResource) {
        setTarResourcePermissions((TarResource) ar, te);
    }
}

private void setTarResourcePermissions(TarResource tr, TarEntry te) {
    te.setUserName(tr.getUserName());
    te.setUserId(tr.getUid());
    te.setGroupName(tr.getGroup());
    te.setGroupId(tr.getGid());
}

private void setFilePermissions(Resource r, TarEntry te, TarFileSet tarFileSet) {
    if (r.size() > TarConstants.MAXSIZE) {
        throw new BuildException("Resource: " + r + " larger than " + TarConstants.MAXSIZE + " bytes.");
    }
    te.setSize(r.getSize());
    if (tarFileSet != null && tarFileSet.hasFileModeBeenSet()) {
        te.setMode(tarFileSet.getMode());
    }
}

private void setUserGroupPermissions(TarEntry te, TarFileSet tarFileSet) {
    if (tarFileSet.hasUserNameBeenSet()) {
        te.setUserName(tarFileSet.getUserName());
    }
    if (tarFileSet.hasGroupBeenSet()) {
        te.setGroupName(tarFileSet.getGroup());
    }
    if (tarFileSet.hasUserIdBeenSet()) {
        te.setUserId(tarFileSet.getUid());
    }
    if (tarFileSet.hasGroupIdBeenSet()) {
        te.setGroupId(tarFileSet.getGid());
    }
}

private void writeTarEntry(Resource r, TarOutputStream tOut, TarEntry te) throws IOException {
    InputStream in = null;
    try {
        tOut.putNextEntry(te);
        if (!r.isDirectory()) {
            writeResourceToTar(r, tOut);
        }
        tOut.closeEntry();
    } finally {
        FileUtils.close(in);
    }
}

private void writeResourceToTar(Resource r, TarOutputStream tOut) throws IOException {
    InputStream in = r.getInputStream();
    byte[] buffer = new byte[BUFFER_SIZE];
    int count;
    do {
        count = in.read(buffer, 0, buffer.length);
        if (count != -1) {
            tOut.write(buffer, 0, count);
        }
    } while (count != -1);
}