private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    } else {
        return checkFilePath();
    }
}

private boolean checkFilePath() {
    String[] paths = filepath.list();
    for (String pathString : paths) {
        log("Searching " + pathString, Project.MSG_VERBOSE);
        File path = new File(pathString);
        if (isFileOrDirectoryFound(path, pathString)) {
            return true;
        }
        File parent = path.getParentFile();
        if (isParentDirectoryFound(parent)) {
            return true;
        }
        if (isFileInDirectoryOrParentFound(path, parent)) {
            return true;
        }
    }
    return false;
}

private boolean isFileOrDirectoryFound(File path, String pathString) {
    if (path.exists() && (filename.equals(pathString) || filename.equals(path.getName()))) {
        if (type == null) {
            log("Found: " + path, Project.MSG_VERBOSE);
            return true;
        } else if ((type.isDir() && path.isDirectory()) || (type.isFile() && path.isFile())) {
            log("Found " + (type.isDir() ? "directory: " : "file: ") + path, Project.MSG_VERBOSE);
            return true;
        }
    }
    return false;
}

private boolean isParentDirectoryFound(File parent) {
    if (parent != null && parent.exists() && filename.equals(parent.getAbsolutePath())) {
        if (type == null || type.isDir()) {
            log("Found: " + parent, Project.MSG_VERBOSE);
            return true;
        }
    }
    return false;
}

private boolean isFileInDirectoryOrParentFound(File path, File parent) {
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