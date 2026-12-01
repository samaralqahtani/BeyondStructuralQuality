private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    }

    String[] paths = filepath.list();
    for (int i = 0; i < paths.length; i++) {
        String pathName = paths[i];
        File path = new File(pathName);

        log("Searching " + pathName, Project.MSG_VERBOSE);

        if (matchesListedPath(path, pathName)) {
            return checkListedPath(path);
        }

        File parent = path.getParentFile();
        if (matchesParentPath(parent)) {
            return checkListedParent(parent);
        }

        if (checkRelativePaths(path, parent)) {
            return true;
        }
    }
    return false;
}

private boolean matchesListedPath(File path, String pathName) {
    return path.exists()
        && (filename.equals(pathName) || filename.equals(path.getName()));
}

private boolean checkListedPath(File path) {
    if (type == null) {
        log("Found: " + path, Project.MSG_VERBOSE);
        return true;
    }

    if (type.isDir() && path.isDirectory()) {
        log("Found directory: " + path, Project.MSG_VERBOSE);
        return true;
    }

    if (type.isFile() && path.isFile()) {
        log("Found file: " + path, Project.MSG_VERBOSE);
        return true;
    }

    return false;
}

private boolean matchesParentPath(File parent) {
    return parent != null
        && parent.exists()
        && filename.equals(parent.getAbsolutePath());
}

private boolean checkListedParent(File parent) {
    if (type == null) {
        log("Found: " + parent, Project.MSG_VERBOSE);
        return true;
    }

    if (type.isDir()) {
        log("Found directory: " + parent, Project.MSG_VERBOSE);
        return true;
    }

    return false;
}

private boolean checkRelativePaths(File path, File parent) {
    if (path.exists() && path.isDirectory()
        && checkFile(new File(path, filename), filename + " in " + path)) {
        return true;
    }

    while (searchParents && parent != null && parent.exists()) {
        if (checkFile(new File(parent, filename),
                      filename + " in " + parent)) {
            return true;
        }
        parent = parent.getParentFile();
    }

    return false;
}