public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }

    try {
        String resolvedFilename = resolveFilePath(filename);

        if (isFileAlreadyParsed(resolvedFilename)) {
            return pathModuleMap.get(resolvedFilename);
        }

        parsedFiles.add(resolvedFilename);
        logVerbose("Parsing: " + resolvedFilename);

        return parseAndRegisterModule(resolvedFilename, db, freg);
    } catch (FileNotFoundException e) {
        handleFileNotFoundException(filename, e);
    } catch (ParseException e) {
        handleParseException(filename, e);
    }

    return null;
}

private static String resolveFilePath(String filename) throws FileNotFoundException {
    File file = new File(filename);

    if (!file.exists()) {
        List<String> searchPaths = buildSearchPaths();
        for (String path : searchPaths) {
            file = new File(Paths.get(path, filename).toString());
            if (file.exists()) {
                return file.getAbsolutePath();
            }
        }
    }

    if (!file.exists()) {
        throw new FileNotFoundException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")");
    }

    return file.getAbsolutePath();
}

private static List<String> buildSearchPaths() {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);

    String aiddlPathStr = System.getenv("AIDDL_PATH");
    if (aiddlPathStr != null) {
        String sep = determinePathSeparator();
        Collections.addAll(paths, aiddlPathStr.split(sep));
    }

    return paths;
}

private static String determinePathSeparator() {
    return System.getProperty("os.name").toLowerCase().contains("win") ? ";" : ":";
}

private static boolean isFileAlreadyParsed(String filename) {
    if (parsedFiles.contains(filename)) {
        logVerbose("Already parsed: " + filename);
        return true;
    }
    return false;
}

private static Term parseAndRegisterModule(String filename, Container db, FunctionRegistry freg) throws FileNotFoundException, ParseException {
    File file = new File(filename);
    String content = readFileContent(file);

    String prevFolder = currentFolder;
    currentFolder = file.getParent();

    try (InputStream inStream = new ByteArrayInputStream(content.getBytes())) {
        AIDDLParser aiddlParser = new AIDDLParser(inStream);
        Term moduleName = aiddlParser.DomainDefinition(db, freg);

        updateModuleMaps(moduleName, file);
        validateOpenExpressions(file);

        return moduleName;
    } finally {
        currentFolder = prevFolder;
    }
}

private static String readFileContent(File file) throws FileNotFoundException {
    try {
        return new String(Files.readAllBytes(file.toPath()));
    } catch (IOException e) {
        throw new FileNotFoundException("Error reading file: " + file.getAbsolutePath());
    }
}

private static void updateModuleMaps(Term moduleName, File file) {
    modulePathMap.put(moduleName, file.getParent() + File.separator);
    moduleFileMap.put(moduleName, file.getAbsolutePath());
    pathModuleMap.put(file.getAbsolutePath(), moduleName);
}

private static void validateOpenExpressions(File file) throws ParseException {
    if (open) {
        throw new ParseException("Unclosed expression in: " + file);
    }
}

private static void handleFileNotFoundException(String filename, FileNotFoundException e) {
    parsedFiles.forEach(System.err::println);
    System.err.println("Error: Could not find " + filename);
    e.printStackTrace();
    System.exit(1);
}

private static void handleParseException(String filename, ParseException e) {
    System.err.println("Error in file: " + filename);
    e.printStackTrace();
    System.exit(1);
}

private static void logVerbose(String message) {
    if (verbose) {
        System.out.println(message);
    }
}