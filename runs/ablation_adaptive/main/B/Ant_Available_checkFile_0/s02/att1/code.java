private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    } else {
        String[] paths = filepath.list();
        for (String path : paths) {
            log("Searching " + path, Project.MSG_VERBOSE);
            File file = new File(path);
            if (isFileExistsAndMatches(file, path) || isParentFileMatches(file)) {
                return true;
            }
            if (isFileExistsAndDirectory(file) && checkFileInDirectory(file)) {
                return true;
            }
            if (searchParents && checkFileInParentDirectory(file)) {
                return true;
            }
        }
    }
    return false;
}

private boolean isFileExistsAndMatches(File file, String path) {
    return file.exists() && (filename.equals(path) || filename.equals(file.getName())) && isTypeMatches(file);
}

private boolean isParentFileMatches(File file) {
    File parent = file.getParentFile();
    return parent != null && parent.exists() && filename.equals(parent.getAbsolutePath()) && isTypeMatches(parent);
}

private boolean isTypeMatches(File file) {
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

private boolean isFileExistsAndDirectory(File file) {
    return file.exists() && file.isDirectory();
}

private boolean checkFileInDirectory(File file) {
    return checkFile(new File(file, filename), filename + " in " + file);
}

private boolean checkFileInParentDirectory(File file) {
    File parent = file.getParentFile();
    while (parent != null && parent.exists()) {
        if (checkFile(new File(parent, filename), filename + " in " + parent)) {
            return true;
        }
        parent = parent.getParentFile();
    }
    return false;
}