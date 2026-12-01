protected void tarResource(Resource r, TarOutputStream tOut, String vPath,
                           TarFileSet tarFileSet)
    throws IOException {

    if (!r.isExists()) {
        return;
    }

    vPath = prepareVPath(tarFileSet, vPath, r);
    if (vPath == null) {
        return;
    }

    if (vPath.length() >= TarConstants.NAMELEN) {
        if (!handleLongName(vPath)) {
            return;
        }
    }

    TarEntry te = createTarEntry(r, vPath, tarFileSet);
    writeEntry(tOut, r, te);
}

private String prepareVPath(TarFileSet tarFileSet, String vPath, Resource r) {
    boolean preserveLeadingSlashes = false;

    if (tarFileSet != null) {
        String fullpath = tarFileSet.getFullpath(this.getProject());
        if (fullpath.length() > 0) {
            vPath = fullpath;
        } else {
            if (vPath.length() <= 0) {
                return null;
            }

            String prefix = tarFileSet.getPrefix(this.getProject());
            if (prefix.length() > 0 && !prefix.endsWith("/")) {
                prefix = prefix + "/";
            }
            vPath = prefix + vPath;
        }

        preserveLeadingSlashes = tarFileSet.getPreserveLeadingSlashes();

        if (vPath.startsWith("/") && !preserveLeadingSlashes) {
            int l = vPath.length();
            if (l <= 1) {
                return null;
            }
            vPath = vPath.substring(1, l);
        }
    }

    if (r.isDirectory() && !vPath.endsWith("/")) {
        vPath += "/";
    }

    return vPath;
}

private boolean handleLongName(String vPath) {
    if (longFileMode.isOmitMode()) {
        log("Omitting: " + vPath, Project.MSG_INFO);
        return false;
    } else if (longFileMode.isWarnMode()) {
        log("Entry: " + vPath + " longer than "
            + TarConstants.NAMELEN + " characters.",
            Project.MSG_WARN);
        if (!longWarningGiven) {
            log("Resulting tar file can only be processed "
                + "successfully by GNU compatible tar commands",
                Project.MSG_WARN);
            longWarningGiven = true;
        }
    } else if (longFileMode.isFailMode()) {
        throw new BuildException("Entry: " + vPath
                + " longer than " + TarConstants.NAMELEN
                + "characters.", getLocation());
    }
    return true;
}

private TarEntry createTarEntry(Resource r, String vPath, TarFileSet tarFileSet) {
    TarEntry te = new TarEntry(vPath, tarFileSet.getPreserveLeadingSlashes());
    te.setModTime(r.getLastModified());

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
            throw new BuildException(
                "Resource: " + r + " larger than "
                + TarConstants.MAXSIZE + " bytes.");
        }
        te.setSize(r.getSize());
        if (tarFileSet != null && tarFileSet.hasFileModeBeenSet()) {
            te.setMode(tarFileSet.getMode());
        }
    } else if (tarFileSet != null && tarFileSet.hasDirModeBeenSet()) {
        te.setMode(tarFileSet.getDirMode(this.getProject()));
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

    return te;
}

private void writeEntry(TarOutputStream tOut, Resource r, TarEntry te) throws IOException {
    InputStream in = null;
    try {
        tOut.putNextEntry(te);

        if (!r.isDirectory()) {
            in = r.getInputStream();

            byte[] buffer = new byte[BUFFER_SIZE];
            int count = 0;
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