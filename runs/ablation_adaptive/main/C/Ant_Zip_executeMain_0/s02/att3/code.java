private void logAction() {
    if (!skipWriting) {
        String action = doUpdate ? "Updating " : "Building ";
        log(action + archiveType + ": " + zipFile.getAbsolutePath());
    }
}