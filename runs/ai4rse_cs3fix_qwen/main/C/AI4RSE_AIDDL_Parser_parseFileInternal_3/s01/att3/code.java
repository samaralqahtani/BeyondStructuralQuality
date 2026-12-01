public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }

    try {
        String resolvedPath = findFile(filename);
        if (resolvedPath == null) {
            reportMissingFile(filename);
            throw new FileNotFoundException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")");
        }

        return parseResolvedFile(resolvedPath, db, freg);
    } catch (ParseException e) {
        handleParseException(e, filename);
    } catch (IOException e) {
        handleIoException(e);
    }
    return null;
}

private static String findFile(String filename) throws IOException {
    File file = new File(filename);
    if (file.exists()) {
        return filename;
    }

    List<String> searchPaths = buildSearchPaths();
    for (String path : searchPaths) {
        File candidate = new File(path, filename);
        if (candidate.exists()) {
            return candidate.getPath();
        }
    }
    return null;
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

private static Term parseResolvedFile(String filePath, Container db, FunctionRegistry freg) throws IOException, ParseException {
    parsedFiles.add(filePath);
    if (verbose) {
        System.out.println("Parsing: " + filePath);
    }

    File file = new File(filePath);
    String content = readContent(file);
    
    String previousFolder = currentFolder;
    currentFolder = file.getParent();
    
    try {
        Term moduleName = parseContent(content, db, freg);
        registerModule(moduleName, file);
        
        if (open) {
            throw new ParseException("Unclosed expression in: " + file);
        }
        return moduleName;
    } finally {
        currentFolder = previousFolder;
    }
}

private static String readContent(File file) throws IOException {
    return new String(Files.readAllBytes(Paths.get(file.toURI())));
}

private static Term parseContent(String content, Container db, FunctionRegistry freg) throws ParseException {
    InputStream inStream = new ByteArrayInputStream(content.getBytes());
    AIDDLParser parser = new AIDDLParser(inStream);
    return parser.DomainDefinition(db, freg);
}

private static void registerModule(Term moduleName, File file) {
    modulePathMap.put(moduleName, file.getAbsoluteFile().getParent() + "/");
    moduleFileMap.put(moduleName, file.getAbsolutePath());
    pathModuleMap.put(file.getAbsolutePath(), moduleName);
}

private static void reportMissingFile(String filename) {
    parsedFiles.forEach(System.err::println);
}

private static void handleParseException(ParseException e, String filename) {
    System.err.println("In file " + filename);
    e.printStackTrace();
    System.exit(1);
}

private static void handleIoException(IOException e) {
    e.printStackTrace();
    System.exit(1);
}