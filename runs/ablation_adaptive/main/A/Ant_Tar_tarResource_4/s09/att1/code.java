protected void tarResource(Resource r, TarOutputStream tOut, String vPath, TarFileSet tarFileSet) throws IOException {
    if (!r.isExists()) {
        return;
    }

    boolean preserveLeadingSlashes = false;
    vPath = getVPath(vPath, tarFileSet);
    preserveLeadingSlashes = getPreserveLeadingSlashes(tarFileSet, vPath, preserveLeadingSlashes);

    if (r.isDirectory() && !vPath.endsWith("/")) {
        vPath += "/";
    }

    checkVPathLength(vPath);

    TarEntry te = createTarEntry(r, vPath, preserveLeadingSlashes, tarFileSet);

    writeTarEntry(r, tOut, te);
}

private String getVPath(String vPath, TarFileSet tarFileSet) {
    if (tarFileSet != null) {
        String fullpath = tarFileSet.getFullpath(this.getProject());
        if (fullpath.length() > 0) {
            vPath = fullpath;
        } else {
            vPath = getPrefixedVPath(vPath, tarFileSet);
        }
    }
    return vPath;
}

private String getPrefixedVPath(String vPath, TarFileSet tarFileSet) {
    if (vPath.length() <= 0) {
        return vPath;
    }

    String prefix = tarFileSet.getPrefix(this.getProject());
    if (prefix.length() > 0 && !prefix.endsWith("/")) {
        prefix = prefix + "/";
    }
    return prefix + vPath;
}

private boolean getPreserveLeadingSlashes(TarFileSet tarFileSet, String vPath, boolean preserveLeadingSlashes) {
    if (tarFileSet != null) {
        preserveLeadingSlashes = tarFileSet.getPreserveLeadingSlashes();

        if (vPath.startsWith("/") && !preserveLeadingSlashes) {
            int l = vPath.length();
            if (l <= 1) {
                return preserveLeadingSlashes;
            }
            vPath = vPath.substring(1, l);
        }
    }
    return preserveLeadingSlashes;
}

private void checkVPathLength(String vPath) {
    if (vPath.length() >= TarConstants.NAMELEN) {
        if (longFileMode.isOmitMode()) {
            log("Omitting: " + vPath, Project.MSG_INFO);
        } else if (longFileMode.isWarnMode()) {
            logLongVPathWarning(vPath);
        } else if (longFileMode.isFailMode()) {
            throw new BuildException("Entry: " + vPath + " longer than " + TarConstants.NAMELEN + "characters.", getLocation());
        }
    }
}

private void logLongVPathWarning(String vPath) {
    log("Entry: " + vPath + " longer than " + TarConstants.NAMELEN + " characters.", Project.MSG_WARN);
    if (!longWarningGiven) {
        log("Resulting tar file can only be processed " + "successfully by GNU compatible tar commands", Project.MSG_WARN);
        longWarningGiven = true;
    }
}

private TarEntry createTarEntry(Resource r, String vPath, boolean preserveLeadingSlashes, TarFileSet tarFileSet) {
    TarEntry te = new TarEntry(vPath, preserveLeadingSlashes);
    te.setModTime(r.getLastModified());
    setTarEntryMode(r, te, tarFileSet);
    setTarEntryUserAndGroup(r, te, tarFileSet);
    return te;
}

private void setTarEntryMode(Resource r, TarEntry te, TarFileSet tarFileSet) {
    if (r instanceof ArchiveResource) {
        ArchiveResource ar = (ArchiveResource) r;
        te.setMode(ar.getMode());
        if (r instanceof TarResource) {
            TarResource tr = (TarResource) r;
            te.setUserName(tr.getUserName());
            te.setUserId(tr.getUid());
            te.setGroupName(tr.getGroup());
            te.setGroupId(tr.getGid());
        }
    }

    if (!r.isDirectory()) {
        if (r.size() > TarConstants.MAXSIZE) {
            throw new BuildException("Resource: " + r + " larger than " + TarConstants.MAXSIZE + " bytes.");
        }
        te.setSize(r.getSize());
        if (tarFileSet != null && tarFileSet.hasFileModeBeenSet()) {
            te.setMode(tarFileSet.getMode());
        }
    } else if (tarFileSet != null && tarFileSet.hasDirModeBeenSet()) {
        te.setMode(tarFileSet.getDirMode(this.getProject()));
    }
}

private void setTarEntryUserAndGroup(Resource r, TarEntry te, TarFileSet tarFileSet) {
    if (tarFileSet != null) {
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
}

private void writeTarEntry(Resource r, TarOutputStream tOut, TarEntry te) throws IOException {
    InputStream in = null;
    try {
        tOut.putNextEntry(te);

        if (!r.isDirectory()) {
            in = r.getInputStream();
            byte[] buffer = new byte[BUFFER_SIZE];
            int count;
            do {
                count = in.read(buffer, 0, buffer.length);
                if (count != -1) {
                    tOut.write(buffer, 0, count);
                }
            } while (count != -1);
        }

        tOut.closeEntry();
    } finally {
        FileUtils.close(in);
    }
}