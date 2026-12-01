public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }

    String sep = determinePathSeparator();
    String resolvedFilename = resolveFilePath(filename, sep);

    if (resolvedFilename == null) {
        handleFileNotFound(filename);
    }

    if (parsedFiles.contains(resolvedFilename)) {
        logVerbose("Already parsed: " + resolvedFilename);
        return pathModuleMap.get(resolvedFilename);
    }

    parsedFiles.add(resolvedFilename);
    logVerbose("Parsing: " + resolvedFilename);

    try {
        return parseFileContent(resolvedFilename, db, freg);
    } catch (ParseException e) {
        handleParseException(resolvedFilename, e);
    } catch (FileNotFoundException e) {
        handleFileNotFoundException(e);
    }

    return null;
}

private static String determinePathSeparator() {
    String OS = System.getProperty("os.name").toLowerCase();
    return OS.contains("win") ? ";" : ":";
}

private static String resolveFilePath(String filename, String sep) {
    File file = new File(filename);

    if (!file.exists()) {
        List<String> searchPaths = buildSearchPaths(sep);
        for (String path : searchPaths) {
            file = new File(path + "/" + filename);
            if (file.exists()) {
                return file.getAbsolutePath();
            }
        }
    }

    return file.exists() ? file.getAbsolutePath() : null;
}

private static List<String> buildSearchPaths(String sep) {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);

    String aiddlPathStr = System.getenv("AIDDL_PATH");
    if (aiddlPathStr != null) {
        Collections.addAll(paths, aiddlPathStr.split(sep));
    }

    return paths;
}

private static void handleFileNotFound(String filename) {
    parsedFiles.forEach(System.err::println);
    throw new RuntimeException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")");
}

private static Term parseFileContent(String filename, Container db, FunctionRegistry freg) throws FileNotFoundException, ParseException {
    File file = new File(filename);
    String content = new Scanner(file).useDelimiter("\\Z").next();

    String prevFolder = currentFolder;
    currentFolder = file.getParent();

    InputStream inStream = new ByteArrayInputStream(content.getBytes());
    AIDDLParser aiddlParser = new AIDDLParser(inStream);

    Term moduleName = aiddlParser.DomainDefinition(db, freg);

    updateModuleMaps(moduleName, file);
    validateOpenExpressions(file);

    currentFolder = prevFolder;
    return moduleName;
}

private static void updateModuleMaps(Term moduleName, File file) {
    modulePathMap.put(moduleName, file.getAbsoluteFile().getParent() + "/");
    moduleFileMap.put(moduleName, file.getAbsolutePath());
    pathModuleMap.put(file.getAbsolutePath(), moduleName);
}

private static void validateOpenExpressions(File file) throws ParseException {
    if (open) {
        throw new ParseException("Unclosed expression in: " + file);
    }
}

private static void handleParseException(String filename, ParseException e) {
    System.err.println("In file " + filename);
    e.printStackTrace();
    System.exit(1);
}

private static void handleFileNotFoundException(FileNotFoundException e) {
    e.printStackTrace();
    System.exit(1);
}

private static void logVerbose(String message) {
    if (verbose) {
        System.out.println(message);
    }
}