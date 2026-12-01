public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    ensureAiddlPathLoaded();

    String resolvedFilename = resolveFilePath(filename);
    if (resolvedFilename == null) {
        handleFileNotFound(filename);
        return null; // Unreachable, but required for compilation
    }

    if (isFileAlreadyParsed(resolvedFilename)) {
        return pathModuleMap.get(resolvedFilename);
    }

    parsedFiles.add(resolvedFilename);
    logVerbose("Parsing: " + resolvedFilename);

    try {
        String content = readFileContent(resolvedFilename);
        return parseContent(content, resolvedFilename, db, freg);
    } catch (IOException | ParseException e) {
        handleParseException(resolvedFilename, e);
    }
    return null;
}

private static void ensureAiddlPathLoaded() {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }
}

private static String resolveFilePath(String filename) {
    File file = new File(filename);
    if (file.exists()) {
        return filename;
    }

    List<String> searchPaths = buildSearchPaths();
    for (String path : searchPaths) {
        file = new File(path + "/" + filename);
        if (file.exists()) {
            return path + "/" + filename;
        }
    }
    return null;
}

private static List<String> buildSearchPaths() {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);

    String aiddlPathStr = System.getenv("AIDDL_PATH");
    if (aiddlPathStr != null) {
        String separator = determinePathSeparator();
        Collections.addAll(paths, aiddlPathStr.split(separator));
    }
    return paths;
}

private static String determinePathSeparator() {
    return System.getProperty("os.name").toLowerCase().contains("win") ? ";" : ":";
}

private static void handleFileNotFound(String filename) {
    logParsedFiles();
    throwUnchecked(new FileNotFoundException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")"));
}

private static boolean isFileAlreadyParsed(String filename) {
    if (parsedFiles.contains(filename)) {
        logVerbose("Already parsed: " + filename);
        return true;
    }
    return false;
}

private static String readFileContent(String filename) throws IOException {
    return new String(Files.readAllBytes(Paths.get(filename)));
}

private static Term parseContent(String content, String filename, Container db, FunctionRegistry freg) throws ParseException {
    String previousFolder = currentFolder;
    currentFolder = new File(filename).getParent();

    try (InputStream inStream = new ByteArrayInputStream(content.getBytes())) {
        AIDDLParser aiddlParser = new AIDDLParser(inStream);
        Term moduleName = aiddlParser.DomainDefinition(db, freg);

        updateModuleMaps(moduleName, filename);
        validateOpenExpression(filename);

        return moduleName;
    } finally {
        currentFolder = previousFolder;
    }
}

private static void updateModuleMaps(Term moduleName, String filename) {
    File file = new File(filename);
    modulePathMap.put(moduleName, file.getAbsoluteFile().getParent() + "/");
    moduleFileMap.put(moduleName, file.getAbsolutePath());
    pathModuleMap.put(filename, moduleName);
}

private static void validateOpenExpression(String filename) throws ParseException {
    if (open) {
        throw new ParseException("Unclosed expression in: " + filename);
    }
}

private static void handleParseException(String filename, Exception e) {
    System.err.println("In file " + filename);
    e.printStackTrace();
    System.exit(1);
}

private static void logParsedFiles() {
    parsedFiles.forEach(System.err::println);
}

private static void logVerbose(String message) {
    if (verbose) {
        System.out.println(message);
    }
}

@SuppressWarnings("unchecked")
private static <T extends Throwable> void throwUnchecked(Throwable throwable) throws T {
    throw (T) throwable;
}