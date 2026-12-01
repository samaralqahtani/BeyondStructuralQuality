protected void tarResource(Resource r, TarOutputStream tOut, String vPath, TarFileSet tarFileSet) throws IOException {
    if (!r.isExists()) {
        return;
    }

    vPath = getVPath(tarFileSet, vPath);
    boolean preserveLeadingSlashes = getPreserveLeadingSlashes(tarFileSet, vPath);

    if (r.isDirectory() && !vPath.endsWith("/")) {
        vPath += "/";
    }

    handleLongVPath(vPath);

    TarEntry te = createTarEntry(r, vPath, preserveLeadingSlashes, tarFileSet);

    writeEntryToTar(tOut, r, te);
}

private String getVPath(TarFileSet tarFileSet, String vPath) {
    if (tarFileSet != null) {
        String fullpath = tarFileSet.getFullpath(this.getProject());
        if (fullpath.length() > 0) {
            vPath = fullpath;
        } else {
            vPath = getPrefixedVPath(tarFileSet, vPath);
        }
    }
    return vPath;
}

private String getPrefixedVPath(TarFileSet tarFileSet, String vPath) {
    if (vPath.length() <= 0) {
        return vPath;
    }

    String prefix = tarFileSet.getPrefix(this.getProject());
    if (prefix.length() > 0 && !prefix.endsWith("/")) {
        prefix = prefix + "/";
    }
    return prefix + vPath;
}

private boolean getPreserveLeadingSlashes(TarFileSet tarFileSet, String vPath) {
    boolean preserveLeadingSlashes = false;
    if (tarFileSet != null) {
        preserveLeadingSlashes = tarFileSet.getPreserveLeadingSlashes();
        if (vPath.startsWith("/") && !preserveLeadingSlashes) {
            vPath = vPath.substring(1);
        }
    }
    return preserveLeadingSlashes;
}

private void handleLongVPath(String vPath) {
    if (vPath.length() >= TarConstants.NAMELEN) {
        if (longFileMode.isOmitMode()) {
            log("Omitting: " + vPath, Project.MSG_INFO);
        } else if (longFileMode.isWarnMode()) {
            warnLongVPath(vPath);
        } else if (longFileMode.isFailMode()) {
            throw new BuildException("Entry: " + vPath + " longer than " + TarConstants.NAMELEN + "characters.", getLocation());
        }
    }
}

private void warnLongVPath(String vPath) {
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
        te.setMode(((ArchiveResource) r).getMode());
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
    if (r instanceof TarResource) {
        TarResource tr = (TarResource) r;
        te.setUserName(tr.getUserName());
        te.setUserId(tr.getUid());
        te.setGroupName(tr.getGroup());
        te.setGroupId(tr.getGid());
    }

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

private void writeEntryToTar(TarOutputStream tOut, Resource r, TarEntry te) throws IOException {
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