protected void tarResource(Resource r, TarOutputStream tOut, String vPath, TarFileSet tarFileSet) throws IOException {
    if (!r.isExists()) {
        return;
    }

    vPath = getVPath(vPath, tarFileSet);
    boolean preserveLeadingSlashes = getPreserveLeadingSlashes(tarFileSet);

    if (vPath.startsWith("/") && !preserveLeadingSlashes) {
        vPath = removeLeadingSlash(vPath);
    }

    vPath = appendSlashForDirectory(r, vPath);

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

private boolean getPreserveLeadingSlashes(TarFileSet tarFileSet) {
    return tarFileSet != null && tarFileSet.getPreserveLeadingSlashes();
}

private String removeLeadingSlash(String vPath) {
    int l = vPath.length();
    if (l > 1) {
        vPath = vPath.substring(1, l);
    }
    return vPath;
}

private String appendSlashForDirectory(Resource r, String vPath) {
    if (r.isDirectory() && !vPath.endsWith("/")) {
        vPath += "/";
    }
    return vPath;
}

private void checkVPathLength(String vPath) {
    if (vPath.length() >= TarConstants.NAMELEN) {
        handleLongVPath(vPath);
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