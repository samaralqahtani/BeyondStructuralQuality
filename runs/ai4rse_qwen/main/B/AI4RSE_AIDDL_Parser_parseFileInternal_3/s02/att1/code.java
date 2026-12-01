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
    } catch (ParseException e) {
        handleParseException(e, filename);
    } catch (IOException e) {
        handleIoException(e);
    }
    
    return null;
}

private static File locateFile(String filename) {
    File file = new File(filename);
    
    if (file.exists()) {
        return file;
    }

    String aiddlPathStr = System.getenv("AIDDL_PATH");
    List<String> paths = buildSearchPaths(aiddlPathStr);
    
    for (String path : paths) {
        file = new File(path + "/" + filename);
        if (file.exists()) {
            return file;
        }
    }
    
    return new File(filename); // Return original file if not found
}

private static List<String> buildSearchPaths(String aiddlPathStr) {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);
    
    if (aiddlPathStr != null) {
        String separator = System.getProperty("os.name").toLowerCase().contains("win") ? ";" : ":";
        Collections.addAll(paths, aiddlPathStr.split(separator));
    }
    
    return paths;
}

private static Term processFile(File file, String filename, Container db, FunctionRegistry freg) 
        throws IOException, ParseException {
    
    parsedFiles.add(filename);
    if (verbose) {
        System.out.println("Parsing: " + filename);
    }

    String content = readFileContent(file);
    String prevFolder = currentFolder;
    currentFolder = file.getParent();

    try {
        InputStream inStream = new ByteArrayInputStream(content.getBytes());
        AIDDLParser aiddlParser = new AIDDLParser(inStream);
        
        Term moduleName = aiddlParser.DomainDefinition(db, freg);
        
        registerModuleMappings(moduleName, file, filename);
        
        if (open) {
            throw new ParseException("Unclosed expression in: " + file);
        }
        
        return moduleName;
    } finally {
        currentFolder = prevFolder;
    }
}

private static String readFileContent(File file) throws FileNotFoundException {
    Scanner scanner = new Scanner(file);
    try {
        scanner.useDelimiter("\\Z");
        return scanner.next();
    } finally {
        scanner.close();
    }
}

private static void registerModuleMappings(Term moduleName, File file, String filename) {
    Parser.modulePathMap.put(moduleName, file.getAbsoluteFile().getParent() + "/");
    Parser.moduleFileMap.put(moduleName, file.getAbsolutePath());
    Parser.pathModuleMap.put(filename, moduleName);
}

private static void printParsedFiles() {
    for (String fname : parsedFiles) {
        System.err.println(fname);
    }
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