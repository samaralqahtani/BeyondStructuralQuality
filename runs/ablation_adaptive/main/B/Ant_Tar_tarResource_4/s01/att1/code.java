protected void tarResource(Resource r, TarOutputStream tOut, String vPath, TarFileSet tarFileSet) throws IOException {
    if (!r.isExists()) {
        return;
    }

    vPath = prepareVPath(r, vPath, tarFileSet);

    if (vPath == null) {
        return;
    }

    if (r.isDirectory() && !vPath.endsWith("/")) {
        vPath += "/";
    }

    checkVPathLength(vPath);

    TarEntry te = createTarEntry(r, vPath, tarFileSet);

    writeResourceToTar(r, tOut, te);
}

private String prepareVPath(Resource r, String vPath, TarFileSet tarFileSet) {
    boolean preserveLeadingSlashes = false;

    if (tarFileSet != null) {
        String fullpath = tarFileSet.getFullpath(this.getProject());
        if (fullpath.length() > 0) {
            vPath = fullpath;
        } else {
            vPath = prepareVPathWithPrefix(vPath, tarFileSet);
        }

        preserveLeadingSlashes = tarFileSet.getPreserveLeadingSlashes();

        if (vPath.startsWith("/") && !preserveLeadingSlashes) {
            vPath = removeLeadingSlash(vPath);
        }
    }

    return vPath;
}

private String prepareVPathWithPrefix(String vPath, TarFileSet tarFileSet) {
    if (vPath.length() <= 0) {
        return null;
    }

    String prefix = tarFileSet.getPrefix(this.getProject());
    if (prefix.length() > 0 && !prefix.endsWith("/")) {
        prefix = prefix + "/";
    }
    return prefix + vPath;
}

private String removeLeadingSlash(String vPath) {
    int l = vPath.length();
    if (l <= 1) {
        return null;
    }
    return vPath.substring(1, l);
}

private void checkVPathLength(String vPath) {
    if (vPath.length() >= TarConstants.NAMELEN) {
        if (longFileMode.isOmitMode()) {
            log("Omitting: " + vPath, Project.MSG_INFO);
        } else if (longFileMode.isWarnMode()) {
            logLongEntryWarning(vPath);
        } else if (longFileMode.isFailMode()) {
            throw new BuildException("Entry: " + vPath + " longer than " + TarConstants.NAMELEN + "characters.", getLocation());
        }
    }
}

private void logLongEntryWarning(String vPath) {
    log("Entry: " + vPath + " longer than " + TarConstants.NAMELEN + " characters.", Project.MSG_WARN);
    if (!longWarningGiven) {
        log("Resulting tar file can only be processed " + "successfully by GNU compatible tar commands", Project.MSG_WARN);
        longWarningGiven = true;
    }
}

private TarEntry createTarEntry(Resource r, String vPath, TarFileSet tarFileSet) {
    TarEntry te = new TarEntry(vPath);
    te.setModTime(r.getLastModified());

    if (r instanceof ArchiveResource) {
        setArchiveResourceProperties(te, (ArchiveResource) r);
    }

    if (!r.isDirectory()) {
        checkResourceSize(r);
        te.setSize(r.getSize());
        if (tarFileSet != null && tarFileSet.hasFileModeBeenSet()) {
            te.setMode(tarFileSet.getMode());
        }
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

private void checkResourceSize(Resource r) {
    if (r.size() > TarConstants.MAXSIZE) {
        throw new BuildException("Resource: " + r + " larger than " + TarConstants.MAXSIZE + " bytes.");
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

private void writeResourceToTar(Resource r, TarOutputStream tOut, TarEntry te) throws IOException {
    InputStream in = null;
    try {
        tOut.putNextEntry(te);

        if (!r.isDirectory()) {
            in = r.getInputStream();
            byte[] buffer = new byte[BUFFER_SIZE];
            int count;
            while ((count = in.read(buffer)) != -1) {
                tOut.write(buffer, 0, count);
            }
        }

        tOut.closeEntry();
    } finally {
        FileUtils.close(in);
    }
}