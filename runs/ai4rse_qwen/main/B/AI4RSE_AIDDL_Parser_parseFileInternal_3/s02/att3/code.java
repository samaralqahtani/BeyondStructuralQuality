public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }

    try {
        File file = locateFile(filename);
        
        if (!file.exists()) {
            printParsedFiles();
            throw new FileNotFoundException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")");
        }

        return processFile(file, filename, db, freg);
    } catch (Exception e) {
        handleError(e, filename);
        return null;
    }
}

private static File locateFile(String filename) {
    File file = new File(filename);
    
    if (file.exists()) {
        return file;
    }

    String aiddlPathStr = System.getenv("AIDDL_PATH");
    List<String> paths = buildSearchPaths(aiddlPathStr);
    
    for (String path : paths) {
        file = new File(path, filename);
        if (file.exists()) {
            return file;
        }
    }
    
    return new File(filename);
}

private static List<String> buildSearchPaths(String aiddlPathStr) {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);
    
    if (aiddlPathStr != null) {
        String separator = getFileSeparator();
        Collections.addAll(paths, aiddlPathStr.split(separator));
    }
    
    return paths;
}

private static String getFileSeparator() {
    String osName = System.getProperty("os.name").toLowerCase();
    return osName.contains("win") ? ";" : ":";
}

private static Term processFile(File file, String originalFilename, Container db, FunctionRegistry freg) 
        throws IOException, ParseException {
    
    String absolutePath = file.getAbsolutePath();
    parsedFiles.add(absolutePath);
    
    if (verbose) {
        System.out.println("Parsing: " + absolutePath);
    }

    String content = readFileContent(file);
    String prevFolder = currentFolder;
    currentFolder = file.getParent();

    try {
        Term moduleName = parseContent(content, db, freg);
        registerModuleMappings(moduleName, file, originalFilename);
        
        if (open) {
            throw new ParseException("Unclosed expression in: " + file);
        }
        
        return moduleName;
    } finally {
        currentFolder = prevFolder;
    }
}

private static String readFileContent(File file) throws FileNotFoundException {
    try (Scanner scanner = new Scanner(file)) {
        scanner.useDelimiter("\\Z");
        return scanner.hasNext() ? scanner.next() : "";
    }
}

private static Term parseContent(String content, Container db, FunctionRegistry freg) 
        throws ParseException {
    try (InputStream inStream = new ByteArrayInputStream(content.getBytes())) {
        AIDDLParser aiddlParser = new AIDDLParser(inStream);
        return aiddlParser.DomainDefinition(db, freg);
    } catch (IOException e) {
        throw new ParseException("IO error during parsing", e);
    }
}

private static void registerModuleMappings(Term moduleName, File file, String originalFilename) {
    Parser.modulePathMap.put(moduleName, file.getAbsoluteFile().getParent() + "/");
    Parser.moduleFileMap.put(moduleName, file.getAbsolutePath());
    Parser.pathModuleMap.put(originalFilename, moduleName);
}

private static void printParsedFiles() {
    parsedFiles.forEach(System.err::println);
}

private static void handleError(Exception e, String filename) {
    if (e instanceof ParseException) {
        System.err.println("In file " + filename);
    }
    e.printStackTrace();
    System.exit(1);
}