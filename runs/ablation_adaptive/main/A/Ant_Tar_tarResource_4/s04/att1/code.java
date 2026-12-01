protected void tarResource(Resource r, TarOutputStream tOut, String vPath, TarFileSet tarFileSet) throws IOException {
    if (!r.isExists()) {
        return;
    }

    vPath = getVPath(vPath, tarFileSet);

    if (vPath == null || vPath.length() >= TarConstants.NAMELEN) {
        handleLongVPath(vPath);
        return;
    }

    TarEntry te = createTarEntry(r, vPath, tarFileSet);

    writeEntryToTar(r, tOut, te);
}

private String getVPath(String vPath, TarFileSet tarFileSet) {
    if (tarFileSet != null) {
        vPath = getVPathFromTarFileSet(vPath, tarFileSet);
    }

    if (vPath != null && vPath.length() > 0 && !vPath.endsWith("/")) {
        vPath += "/";
    }

    return vPath;
}

private String getVPathFromTarFileSet(String vPath, TarFileSet tarFileSet) {
    String fullpath = tarFileSet.getFullpath(this.getProject());
    if (fullpath.length() > 0) {
        vPath = fullpath;
    } else {
        vPath = getPrefixedVPath(vPath, tarFileSet);
    }

    if (vPath.startsWith("/") && !tarFileSet.getPreserveLeadingSlashes()) {
        vPath = vPath.substring(1);
    }

    return vPath;
}

private String getPrefixedVPath(String vPath, TarFileSet tarFileSet) {
    String prefix = tarFileSet.getPrefix(this.getProject());
    if (prefix.length() > 0 && !prefix.endsWith("/")) {
        prefix = prefix + "/";
    }
    return prefix + vPath;
}

private void handleLongVPath(String vPath) {
    if (longFileMode.isOmitMode()) {
        log("Omitting: " + vPath, Project.MSG_INFO);
    } else if (longFileMode.isWarnMode()) {
        logLongVPathWarning(vPath);
    } else if (longFileMode.isFailMode()) {
        throw new BuildException("Entry: " + vPath + " longer than " + TarConstants.NAMELEN + "characters.", getLocation());
    }
}

private void logLongVPathWarning(String vPath) {
    log("Entry: " + vPath + " longer than " + TarConstants.NAMELEN + " characters.", Project.MSG_WARN);
    if (!longWarningGiven) {
        log("Resulting tar file can only be processed successfully by GNU compatible tar commands", Project.MSG_WARN);
        longWarningGiven = true;
    }
}

private TarEntry createTarEntry(Resource r, String vPath, TarFileSet tarFileSet) {
    TarEntry te = new TarEntry(vPath, tarFileSet != null && tarFileSet.getPreserveLeadingSlashes());
    te.setModTime(r.getLastModified());

    if (r instanceof ArchiveResource) {
        setArchiveResourceProperties(te, (ArchiveResource) r);
    }

    if (!r.isDirectory()) {
        setFileProperties(te, r, tarFileSet);
    } else if (tarFileSet != null && tarFileSet.hasDirModeBeenSet()) {
        te.setMode(tarFileSet.getDirMode(this.getProject()));
    }

    if (tarFileSet != null) {
        setTarFileSetProperties(te, tarFileSet);
    }

    return te;
}

private void setArchiveResourceProperties(TarEntry te, ArchiveResource ar) {
    te.setMode(ar.getMode());
    if (ar instanceof TarResource) {
        TarResource tr = (TarResource) ar;
        te.setUserName(tr.getUserName());
        te.setUserId(tr.getUid());
        te.setGroupName(tr.getGroup());
        te.setGroupId(tr.getGid());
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

private void writeEntryToTar(Resource r, TarOutputStream tOut, TarEntry te) throws IOException {
    InputStream in = null;
    try {
        tOut.putNextEntry(te);

        if (!r.isDirectory()) {
            in = r.getInputStream();
            byte[] buffer = new byte[BUFFER_SIZE];
            int count;
            do {
                tOut.write(buffer, 0, count);
                count = in.read(buffer, 0, buffer.length);
            } while (count != -1);
        }

        tOut.closeEntry();
    } finally {
        FileUtils.close(in);
    }
}