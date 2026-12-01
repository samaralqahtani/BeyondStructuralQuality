protected void tarResource(Resource r, TarOutputStream tOut, String vPath, TarFileSet tarFileSet) throws IOException {
    if (!r.isExists()) {
        return;
    }

    vPath = getVPath(tarFileSet, vPath);
    boolean preserveLeadingSlashes = getPreserveLeadingSlashes(tarFileSet, vPath);

    if (r.isDirectory() && !vPath.endsWith("/")) {
        vPath += "/";
    }

    checkVPathLength(vPath);

    TarEntry te = createTarEntry(r, vPath, preserveLeadingSlashes, tarFileSet);

    writeTarEntry(r, tOut, te, tarFileSet);
}

private String getVPath(TarFileSet tarFileSet, String vPath) {
    if (tarFileSet != null) {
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
    }
    return vPath;
}

private boolean getPreserveLeadingSlashes(TarFileSet tarFileSet, String vPath) {
    boolean preserveLeadingSlashes = false;
    if (tarFileSet != null) {
        preserveLeadingSlashes = tarFileSet.getPreserveLeadingSlashes();

        if (vPath.startsWith("/") && !preserveLeadingSlashes) {
            int l = vPath.length();
            if (l > 1) {
                vPath = vPath.substring(1, l);
            }
        }
    }
    return preserveLeadingSlashes;
}

private void checkVPathLength(String vPath) {
    if (vPath.length() >= TarConstants.NAMELEN) {
        if (longFileMode.isOmitMode()) {
            log("Omitting: " + vPath, Project.MSG_INFO);
            return;
        } else if (longFileMode.isWarnMode()) {
            log("Entry: " + vPath + " longer than " + TarConstants.NAMELEN + " characters.", Project.MSG_WARN);
            if (!longWarningGiven) {
                log("Resulting tar file can only be processed " + "successfully by GNU compatible tar commands", Project.MSG_WARN);
                longWarningGiven = true;
            }
        } else if (longFileMode.isFailMode()) {
            throw new BuildException("Entry: " + vPath + " longer than " + TarConstants.NAMELEN + "characters.", getLocation());
        }
    }
}

private TarEntry createTarEntry(Resource r, String vPath, boolean preserveLeadingSlashes, TarFileSet tarFileSet) {
    TarEntry te = new TarEntry(vPath, preserveLeadingSlashes);
    te.setModTime(r.getLastModified());

    if (r instanceof ArchiveResource) {
        setArchiveResourceProperties(te, r, tarFileSet);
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

private void writeTarEntry(Resource r, TarOutputStream tOut, TarEntry te, TarFileSet tarFileSet) throws IOException {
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