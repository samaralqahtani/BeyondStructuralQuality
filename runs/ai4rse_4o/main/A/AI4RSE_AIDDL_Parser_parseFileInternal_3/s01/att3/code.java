public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    initializeModuleFileMap();
    String separator = determinePathSeparator();
    String aiddlPathStr = System.getenv("AIDDL_PATH");

    try {
        File file = locateFile(filename, aiddlPathStr, separator);
        validateFile(file, filename, aiddlPathStr);

        if (isFileAlreadyParsed(filename)) {
            return pathModuleMap.get(filename);
        }

        parsedFiles.add(filename);
        logVerbose("Parsing: " + filename);

        String content = readFileContent(file);
        String previousFolder = switchCurrentFolder(file.getParent());

        Term moduleName = parseContentAndUpdateMaps(content, db, freg, file);
        restorePreviousFolder(previousFolder);

        return moduleName;
    } catch (ParseException | FileNotFoundException e) {
        handleException(e, filename);
    }
    return null;
}

private static void initializeModuleFileMap() {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }
}

private static String determinePathSeparator() {
    return System.getProperty("os.name").toLowerCase().contains("win") ? ";" : ":";
}

private static File locateFile(String filename, String aiddlPathStr, String separator) {
    File file = new File(filename);
    if (file.exists()) {
        return file;
    }

    List<String> searchPaths = buildSearchPaths(aiddlPathStr, separator);
    for (String path : searchPaths) {
        file = new File(path + "/" + filename);
        if (file.exists()) {
            return file;
        }
    }
    return null;
}

private static List<String> buildSearchPaths(String aiddlPathStr, String separator) {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);
    if (aiddlPathStr != null) {
        paths.addAll(Arrays.asList(aiddlPathStr.split(separator)));
    }
    return paths;
}

private static void validateFile(File file, String filename, String aiddlPathStr) throws FileNotFoundException {
    if (file == null || !file.exists()) {
        logParsedFiles();
        throw new FileNotFoundException("Could not find " + filename + " locally or in AIDDL_PATH (" + aiddlPathStr + ")");
    }
}

private static void logParsedFiles() {
    parsedFiles.forEach(System.err::println);
}

private static boolean isFileAlreadyParsed(String filename) {
    if (parsedFiles.contains(filename)) {
        logVerbose("Already parsed: " + filename);
        return true;
    }
    return false;
}

private static String readFileContent(File file) throws FileNotFoundException {
    try (Scanner scanner = new Scanner(file)) {
        scanner.useDelimiter("\\Z");
        return scanner.next();
    }
}

private static String switchCurrentFolder(String newFolder) {
    String previousFolder = currentFolder;
    currentFolder = newFolder;
    return previousFolder;
}

private static void restorePreviousFolder(String previousFolder) {
    currentFolder = previousFolder;
}

private static Term parseContentAndUpdateMaps(String content, Container db, FunctionRegistry freg, File file) throws ParseException {
    try (InputStream inStream = new ByteArrayInputStream(content.getBytes())) {
        AIDDLParser aiddlParser = new AIDDLParser(inStream);
        Term moduleName = aiddlParser.DomainDefinition(db, freg);
        updateParserMaps(moduleName, file);

        if (open) {
            throw new ParseException("Unclosed expression in: " + file);
        }
        return moduleName;
    }
}

private static void updateParserMaps(Term moduleName, File file) {
    String filePath = file.getAbsolutePath();
    String parentPath = file.getAbsoluteFile().getParent() + "/";

    Parser.modulePathMap.put(moduleName, parentPath);
    Parser.moduleFileMap.put(moduleName, filePath);
    Parser.pathModuleMap.put(filePath, moduleName);
}

private static void handleException(Exception e, String filename) {
    System.err.println("In file " + filename);
    e.printStackTrace();
    System.exit(1);
}

private static void logVerbose(String message) {
    if (verbose) {
        System.out.println(message);
    }
}