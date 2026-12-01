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
        
        return processFile(file, db, freg);
    } catch (ParseException e) {
        handleParseException(e, filename);
    } catch (IOException e) {
        handleIOException(e);
    } catch (Exception e) {
        handleGenericException(e);
    }
    
    return null;
}

private static File locateFile(String filename) {
    File file = new File(filename);
    
    if (!file.exists()) {
        String pathSeparator = getPathSeparator();
        List<String> searchPaths = buildSearchPaths(pathSeparator);
        
        for (String path : searchPaths) {
            File candidate = new File(path, filename);
            if (candidate.exists()) {
                return candidate;
            }
        }
    }
    
    return file;
}

private static String getPathSeparator() {
    String osName = System.getProperty("os.name").toLowerCase();
    return osName.contains("win") ? ";" : ":";
}

private static List<String> buildSearchPaths(String separator) {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);
    
    String aiddlPath = System.getenv("AIDDL_PATH");
    if (aiddlPath != null && !aiddlPath.isEmpty()) {
        Collections.addAll(paths, aiddlPath.split(separator));
    }
    
    return paths;
}

private static void printParsedFiles() {
    parsedFiles.forEach(System.err::println);
}

private static Term processFile(File file, Container db, FunctionRegistry freg) 
        throws IOException, ParseException {
    
    String absolutePath = file.getAbsolutePath();
    parsedFiles.add(absolutePath);
    
    if (verbose) {
        System.out.println("Parsing: " + absolutePath);
    }
    
    String previousFolder = currentFolder;
    currentFolder = file.getParent();
    
    try {
        String content = readContentFromFile(file);
        Term moduleName = parseContent(content, db, freg);
        
        updateModuleMaps(file, moduleName);
        
        if (open) {
            throw new ParseException("Unclosed expression in: " + file);
        }
        
        return moduleName;
    } finally {
        currentFolder = previousFolder;
    }
}

private static String readContentFromFile(File file) throws IOException {
    return new String(Files.readAllBytes(file.toPath()));
}

private static Term parseContent(String content, Container db, FunctionRegistry freg) 
        throws ParseException {
    try (InputStream inputStream = new ByteArrayInputStream(content.getBytes())) {
        AIDDLParser parser = new AIDDLParser(inputStream);
        return parser.DomainDefinition(db, freg);
    } catch (IOException e) {
        throw new ParseException("Failed to parse content", e);
    }
}

private static void updateModuleMaps(File file, Term moduleName) {
    String parentPath = file.getAbsoluteFile().getParent() + "/";
    String absolutePath = file.getAbsolutePath();
    
    modulePathMap.put(moduleName, parentPath);
    moduleFileMap.put(moduleName, absolutePath);
    pathModuleMap.put(absolutePath, moduleName);
}

private static void handleParseException(ParseException e, String filename) {
    System.err.println("In file " + filename);
    e.printStackTrace();
    System.exit(1);
}

private static void handleIOException(IOException e) {
    e.printStackTrace();
    System.exit(1);
}

private static void handleGenericException(Exception e) {
    e.printStackTrace();
    System.exit(1);
}