public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }
    
    return parseFileWithHandling(filename, db, freg);
}

private static Term parseFileWithHandling(String filename, Container db, FunctionRegistry freg) {
    try {
        return parseFileSafely(filename, db, freg);
    } catch (ParseException e) {
        handleParseException(e, filename);
    } catch (Exception e) {
        handleGenericException(e);
    }
    return null;
}

private static Term parseFileSafely(String filename, Container db, FunctionRegistry freg) 
        throws Exception {
    String resolvedPath = resolveExistingFilePath(filename);
    if (resolvedPath == null) {
        reportMissingFile(filename);
        throw new FileNotFoundException("Could not find " + filename);
    }
    
    return processResolvedFile(resolvedPath, db, freg);
}

private static String resolveExistingFilePath(String filename) {
    if (new File(filename).exists()) {
        return filename;
    }
    
    return searchForFileInPaths(filename, buildSearchPaths());
}

private static List<String> buildSearchPaths() {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);
    
    String aiddlPath = System.getenv("AIDDL_PATH");
    if (aiddlPath != null) {
        String separator = isWindows() ? ";" : ":";
        Collections.addAll(paths, aiddlPath.split(separator));
    }
    
    return paths;
}

private static boolean isWindows() {
    return System.getProperty("os.name").toLowerCase().contains("win");
}

private static String searchForFileInPaths(String filename, List<String> paths) {
    for (String path : paths) {
        File file = new File(path, filename);
        if (file.exists()) {
            return file.getPath();
        }
    }
    return null;
}

private static void reportMissingFile(String filename) {
    parsedFiles.forEach(System.err::println);
    System.err.println("Could not find " + filename + " locally or in AIDDL_PATH (" + 
                       System.getenv("AIDDL_PATH") + ")");
}

private static Term processResolvedFile(String filepath, Container db, FunctionRegistry freg) 
        throws Exception {
    if (!parsedFiles.contains(filepath)) {
        parsedFiles.add(filepath);
        if (verbose) {
            System.out.println("Parsing: " + filepath);
        }
    }
    
    File file = new File(filepath);
    String prevFolder = currentFolder;
    currentFolder = file.getParent();
    
    try {
        return parseFileContent(file, db, freg);
    } finally {
        currentFolder = prevFolder;
    }
}

private static Term parseFileContent(File file, Container db, FunctionRegistry freg) 
        throws Exception {
    String content = readFileToString(file);
    InputStream inStream = new ByteArrayInputStream(content.getBytes());
    
    AIDDLParser aiddlParser = new AIDDLParser(inStream);
    Term moduleName = aiddlParser.DomainDefinition(db, freg);
    
    updateParserMaps(file, moduleName);
    
    if (open) {
        throw new ParseException("Unclosed expression in: " + file);
    }
    
    return moduleName;
}

private static String readFileToString(File file) throws FileNotFoundException {
    try (Scanner scanner = new Scanner(file)) {
        scanner.useDelimiter("\\Z");
        return scanner.hasNext() ? scanner.next() : "";
    }
}

private static void updateParserMaps(File file, Term moduleName) {
    Parser.modulePathMap.put(moduleName, file.getAbsoluteFile().getParent() + "/");
    Parser.moduleFileMap.put(moduleName, file.getAbsolutePath());
    Parser.pathModuleMap.put(file.getPath(), moduleName);
}

private static void handleParseException(ParseException e, String filename) {
    System.err.println("In file " + filename);
    e.printStackTrace();
    System.exit(1);
}

private static void handleGenericException(Exception e) {
    e.printStackTrace();
    System.exit(1);
}