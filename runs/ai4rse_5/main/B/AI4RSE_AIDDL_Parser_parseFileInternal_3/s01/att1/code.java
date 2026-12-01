public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
	if (moduleFileMap.isEmpty()) {
		loadAiddlPath();
	}

	try {
		String resolvedFilename = resolveFilename(filename);
		File file = new File(resolvedFilename);

		parsedFiles.add(resolvedFilename);
		logParsing(resolvedFilename);

		String content = readFile(file);
		return parseContent(file, resolvedFilename, content, db, freg);
	} catch (ParseException e) {
		System.err.println("In file " + filename);
		e.printStackTrace();
		System.exit(1);
	} catch (FileNotFoundException e) {
		e.printStackTrace();
		System.exit(1);
	}

	return null;
}

private static String resolveFilename(String filename) throws FileNotFoundException {
	if (new File(filename).exists()) {
		return filename;
	}

	List<String> searchPaths = new ArrayList<>();
	searchPaths.add(currentFolder);

	String aiddlPath = System.getenv("AIDDL_PATH");
	if (aiddlPath != null) {
		Collections.addAll(searchPaths, aiddlPath.split(File.pathSeparator));
	}

	for (String path : searchPaths) {
		String candidate = path + "/" + filename;
		if (new File(candidate).exists()) {
			return candidate;
		}
	}

	for (String parsedFile : parsedFiles) {
		System.err.println(parsedFile);
	}

	throw new FileNotFoundException(
			"Could not find " + filename
			+ " locally or in AIDDL_PATH (" + aiddlPath + ")");
}

private static void logParsing(String filename) {
	if (verbose) {
		System.out.println("Parsing: " + filename);
	}
}

private static String readFile(File file) throws FileNotFoundException {
	try (Scanner scanner = new Scanner(file)) {
		scanner.useDelimiter("\\Z");
		return scanner.next();
	}
}

private static Term parseContent(
		File file,
		String filename,
		String content,
		Container db,
		FunctionRegistry freg) throws ParseException {

	String previousFolder = currentFolder;
	currentFolder = file.getParent();

	try {
		InputStream input = new ByteArrayInputStream(content.getBytes());
		AIDDLParser parser = new AIDDLParser(input);
		Term moduleName = parser.DomainDefinition(db, freg);

		registerModule(moduleName, file, filename);
		validateClosedExpressions(file);

		return moduleName;
	} finally {
		currentFolder = previousFolder;
	}
}

private static void registerModule(Term moduleName, File file, String filename) {
	File absoluteFile = file.getAbsoluteFile();
	modulePathMap.put(moduleName, absoluteFile.getParent() + "/");
	moduleFileMap.put(moduleName, absoluteFile.getAbsolutePath());
	pathModuleMap.put(filename, moduleName);
}

private static void validateClosedExpressions(File file) throws ParseException {
	if (open) {
		throw new ParseException("Unclosed expression in: " + file);
	}
}