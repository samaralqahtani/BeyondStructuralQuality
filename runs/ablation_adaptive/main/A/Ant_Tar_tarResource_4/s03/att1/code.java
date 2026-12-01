protected void tarResource(Resource r, TarOutputStream tOut, String vPath, TarFileSet tarFileSet) throws IOException {
    if (!r.isExists()) {
        return;
    }

    vPath = updateVPath(r, vPath, tarFileSet);

    if (vPath.length() >= TarConstants.NAMELEN) {
        handleLongVPath(vPath);
    }

    TarEntry te = createTarEntry(r, vPath, tarFileSet);

    writeTarEntry(r, tOut, te, tarFileSet);
}

private String updateVPath(Resource r, String vPath, TarFileSet tarFileSet) {
    boolean preserveLeadingSlashes = false;

    if (tarFileSet != null) {
        vPath = updateVPathForTarFileSet(vPath, tarFileSet);
        preserveLeadingSlashes = tarFileSet.getPreserveLeadingSlashes();

        if (vPath.startsWith("/") && !preserveLeadingSlashes) {
            vPath = removeLeadingSlash(vPath);
        }
    }

    if (r.isDirectory() && !vPath.endsWith("/")) {
        vPath += "/";
    }

    return vPath;
}

private String updateVPathForTarFileSet(String vPath, TarFileSet tarFileSet) {
    String fullpath = tarFileSet.getFullpath(this.getProject());
    if (fullpath.length() > 0) {
        vPath = fullpath;
    } else {
        if (vPath.length() <= 0) {
            return vPath;
        }

        String prefix = tarFileSet.getPrefix(this.getProject());
        if (prefix.length() > 0 && !prefix.endsWith("/")) {
            prefix = prefix + "/";
        }
        vPath = prefix + vPath;
    }

    return vPath;
}

private String removeLeadingSlash(String vPath) {
    int l = vPath.length();
    if (l <= 1) {
        return vPath;
    }
    return vPath.substring(1, l);
}

private void handleLongVPath(String vPath) {
    if (longFileMode.isOmitMode()) {
        log("Omitting: " + vPath, Project.MSG_INFO);
        return;
    } else if (longFileMode.isWarnMode()) {
        logLongVPathWarning(vPath);
    } else if (longFileMode.isFailMode()) {
        throw new BuildException("Entry: " + vPath + " longer than " + TarConstants.NAMELEN + "characters.", getLocation());
    }
}

private void logLongVPathWarning(String vPath) {
    log("Entry: " + vPath + " longer than " + TarConstants.NAMELEN + " characters.", Project.MSG_WARN);
    if (!longWarningGiven) {
        log("Resulting tar file can only be processed " + "successfully by GNU compatible tar commands", Project.MSG_WARN);
        longWarningGiven = true;
    }
}

private TarEntry createTarEntry(Resource r, String vPath, TarFileSet tarFileSet) {
    boolean preserveLeadingSlashes = tarFileSet != null && tarFileSet.getPreserveLeadingSlashes();
    TarEntry te = new TarEntry(vPath, preserveLeadingSlashes);
    te.setModTime(r.getLastModified());

    if (r instanceof ArchiveResource) {
        setArchiveResourceProperties(te, r, tarFileSet);
    }

    if (!r.isDirectory()) {
        setFileProperties(te, r, tarFileSet);
    } else if (tarFileSet != null && tarFileSet.hasDirModeBeenSet()) {
        te.setMode(tarFileSet.getDirMode(this.getProject()));
    }

    return te;
}

private void setArchiveResourceProperties(TarEntry te, Resource r, TarFileSet tarFileSet) {
    ArchiveResource ar = (ArchiveResource) r;
    te.setMode(ar.getMode());
    if (r instanceof TarResource) {
        TarResource tr = (TarResource) r;
        te.setUserName(tr.getUserName());
        te.setUserId(tr.getUid());
        te.setGroupName(tr.getGroup());
        te.setGroupId(tr.getGid());
    }

    if (tarFileSet != null) {
        setTarFileSetProperties(te, tarFileSet);
    }
}

private void setTarFileSetProperties(TarEntry te, TarFileSet tarFileSet) {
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

private void setFileProperties(TarEntry te, Resource r, TarFileSet tarFileSet) {
    if (r.size() > TarConstants.MAXSIZE) {
        throw new BuildException("Resource: " + r + " larger than " + TarConstants.MAXSIZE + " bytes.");
    }
    te.setSize(r.getSize());
    if (tarFileSet != null && tarFileSet.hasFileModeBeenSet()) {
        te.setMode(tarFileSet.getMode());
    }
}

private void writeTarEntry(Resource r, TarOutputStream tOut, TarEntry te, TarFileSet tarFileSet) throws IOException {
    InputStream in = null;
    try {
        tOut.putNextEntry(te);

        if (!r.isDirectory()) {
            in = r.getInputStream();
            writeInputStreamToTar(tOut, in);
        }

        tOut.closeEntry();
    } finally {
        FileUtils.close(in);
    }
}

private void writeInputStreamToTar(TarOutputStream tOut, InputStream in) throws IOException {
    byte[] buffer = new byte[BUFFER_SIZE];
    int count;
    do {
        count = in.read(buffer, 0, buffer.length);
        if (count != -1) {
            tOut.write(buffer, 0, count);
        }
    } while (count != -1);
}