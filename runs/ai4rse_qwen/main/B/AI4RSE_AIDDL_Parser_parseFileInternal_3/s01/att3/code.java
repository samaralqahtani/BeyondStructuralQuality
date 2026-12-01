public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }

    try {
        File file = locateFile(filename);
        
        if (!file.exists()) {
            reportMissingFile(filename);
            throw new FileNotFoundException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")");
        }

        return processAndParseFile(file, db, freg);
    } catch (ParseException e) {
        handleParseException(filename, e);
    } catch (IOException e) {
        handleIOException(e);
    }
    
    return null;
}

private static File locateFile(String filename) {
    File file = new File(filename);
    
    if (file.exists()) {
        return file;
    }

    List<String> searchPaths = buildSearchPaths();
    
    for (String path : searchPaths) {
        file = new File(path, filename);
        if (file.exists()) {
            return file;
        }
    }
    
    return file;
}

private static List<String> buildSearchPaths() {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);
    
    String aiddlPathStr = System.getenv("AIDDL_PATH");
    if (aiddlPathStr != null) {
        String separator = getOsSeparator();
        Collections.addAll(paths, aiddlPathStr.split(separator));
    }
    
    return paths;
}

private static String getOsSeparator() {
    String os = System.getProperty("os.name").toLowerCase();
    return os.contains("win") ? ";" : ":";
}

private static Term processAndParseFile(File file, Container db, FunctionRegistry freg) 
        throws ParseException, IOException {
    
    String absolutePath = file.getAbsolutePath();
    
    // Skip if already parsed - commented out in original
    // if (parsedFiles.contains(absolutePath)) {
    //     if (verbose) {
    //         System.out.println("Already parsed: " + absolutePath);
    //     }
    //     return pathModuleMap.get(absolutePath);
    // }
    
    parsedFiles.add(absolutePath);
    
    if (verbose) {
        System.out.println("Parsing: " + absolutePath);
    }

    String prevFolder = currentFolder;
    currentFolder = file.getParent();
    
    try {
        return parseFileContent(file, db, freg);
    } finally {
        currentFolder = prevFolder;
    }
}

private static Term parseFileContent(File file, Container db, FunctionRegistry freg) 
        throws ParseException, IOException {
    
    String content = new String(Files.readAllBytes(Paths.get(file.toURI())));
    InputStream inStream = new ByteArrayInputStream(content.getBytes());
    
    AIDDLParser aiddlParser = new AIDDLParser(inStream);
    Term moduleName = aiddlParser.DomainDefinition(db, freg);
    
    registerModuleMappings(file, moduleName);
    
    if (open) {
        throw new ParseException("Unclosed expression in: " + file);
    }
    
    return moduleName;
}

private static void registerModuleMappings(File file, Term moduleName) {
    String parentPath = file.getAbsoluteFile().getParent() + "/";
    String absolutePath = file.getAbsolutePath();
    
    Parser.modulePathMap.put(moduleName, parentPath);
    Parser.moduleFileMap.put(moduleName, absolutePath);
    Parser.pathModuleMap.put(absolutePath, moduleName);
}

private static void reportMissingFile(String filename) {
    for (String fname : parsedFiles) {
        System.err.println(fname);
    }
}

private static void handleParseException(String filename, ParseException e) {
    System.err.println("In file " + filename);
    e.printStackTrace();
    System.exit(1);
}

private static void handleIOException(IOException e) {
    e.printStackTrace();
    System.exit(1);
}