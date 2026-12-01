private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    }

    String[] paths = filepath.list();
    for (String pathString : paths) {
        log("Searching " + pathString, Project.MSG_VERBOSE);
        File path = new File(pathString);

        if (isMatchingPath(path, pathString)) {
            return true;
        }

        File parent = path.getParentFile();
        if (isMatchingParent(parent)) {
            return true;
        }

        if (isMatchingInDirectory(path)) {
            return true;
        }

        if (searchParents && isMatchingInParentHierarchy(parent)) {
            return true;
        }
    }
    return false;
}

private boolean isMatchingPath(File path, String pathString) {
    if (path.exists() && (filename.equals(pathString) || filename.equals(path.getName()))) {
        return logAndReturnBasedOnType(path);
    }
    return false;
}

private boolean isMatchingParent(File parent) {
    if (parent != null && parent.exists() && filename.equals(parent.getAbsolutePath())) {
        return logAndReturnBasedOnType(parent);
    }
    return false;
}

private boolean isMatchingInDirectory(File path) {
    if (path.exists() && path.isDirectory()) {
        return checkFile(new File(path, filename), filename + " in " + path);
    }
    return false;
}

private boolean isMatchingInParentHierarchy(File parent) {
    while (parent != null && parent.exists()) {
        if (checkFile(new File(parent, filename), filename + " in " + parent)) {
            return true;
        }
        parent = parent.getParentFile();
    }
    return false;
}

private boolean logAndReturnBasedOnType(File file) {
    if (type == null) {
        log("Found: " + file, Project.MSG_VERBOSE);
        return true;
    } else if (type.isDir() && file.isDirectory()) {
        log("Found directory: " + file, Project.MSG_VERBOSE);
        return true;
    } else if (type.isFile() && file.isFile()) {
        log("Found file: " + file, Project.MSG_VERBOSE);
        return true;
    }
    return false;
}