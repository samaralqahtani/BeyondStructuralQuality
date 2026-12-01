private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    } else {
        String[] paths = filepath.list();
        for (int i = 0; i < paths.length; i++) {
            String pathStr = paths[i];
            log("Searching " + pathStr, Project.MSG_VERBOSE);
            File path = new File(pathStr);
            if (isFileOrDirectoryFound(path, pathStr)) {
                return true;
            }
            File parent = path.getParentFile();
            if (isParentDirectoryFound(parent)) {
                return true;
            }
            if (isFileOrDirectoryInPathFound(path, parent)) {
                return true;
            }
        }
    }
    return false;
}

private boolean isFileOrDirectoryFound(File path, String pathStr) {
    if (path.exists() && (filename.equals(pathStr) || filename.equals(path.getName()))) {
        if (type == null) {
            log("Found: " + path, Project.MSG_VERBOSE);
            return true;
        } else if ((type.isDir() && path.isDirectory()) || (type.isFile() && path.isFile())) {
            log("Found " + (type.isDir() ? "directory: " : "file: ") + path, Project.MSG_VERBOSE);
            return true;
        }
        // not the requested type
        return false;
    }
    return false;
}

private boolean isParentDirectoryFound(File parent) {
    if (parent != null && parent.exists() && filename.equals(parent.getAbsolutePath())) {
        if (type == null || type.isDir()) {
            log("Found: " + parent, Project.MSG_VERBOSE);
            return true;
        }
        // not the requested type
        return false;
    }
    return false;
}

private boolean isFileOrDirectoryInPathFound(File path, File parent) {
    if (path.exists() && path.isDirectory() && checkFile(new File(path, filename), filename + " in " + path)) {
        return true;
    }

    while (searchParents && parent != null && parent.exists()) {
        if (checkFile(new File(parent, filename), filename + " in " + parent)) {
            return true;
        }
        parent = parent.getParentFile();
    }
    return false;
}