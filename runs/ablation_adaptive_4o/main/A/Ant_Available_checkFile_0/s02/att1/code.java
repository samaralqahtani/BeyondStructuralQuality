private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    }

    String[] paths = filepath.list();
    if (paths == null) {
        return false;
    }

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

        if (isMatchingDirectory(path)) {
            if (checkFile(new File(path, filename), filename + " in " + path)) {
                return true;
            }
        }

        if (searchParents && isMatchingParentHierarchy(parent)) {
            return true;
        }
    }

    return false;
}

private boolean isMatchingPath(File path, String pathString) {
    if (path.exists() && (filename.equals(pathString) || filename.equals(path.getName()))) {
        if (type == null) {
            log("Found: " + path, Project.MSG_VERBOSE);
            return true;
        } else if (type.isDir() && path.isDirectory()) {
            log("Found directory: " + path, Project.MSG_VERBOSE);
            return true;
        } else if (type.isFile() && path.isFile()) {
            log("Found file: " + path, Project.MSG_VERBOSE);
            return true;
        }
        return false; // Not the requested type
    }
    return false;
}

private boolean isMatchingParent(File parent) {
    if (parent != null && parent.exists() && filename.equals(parent.getAbsolutePath())) {
        if (type == null) {
            log("Found: " + parent, Project.MSG_VERBOSE);
            return true;
        } else if (type.isDir()) {
            log("Found directory: " + parent, Project.MSG_VERBOSE);
            return true;
        }
        return false; // Not the requested type
    }
    return false;
}

private boolean isMatchingDirectory(File path) {
    return path.exists() && path.isDirectory();
}

private boolean isMatchingParentHierarchy(File parent) {
    while (parent != null && parent.exists()) {
        if (checkFile(new File(parent, filename), filename + " in " + parent)) {
            return true;
        }
        parent = parent.getParentFile();
    }
    return false;
}