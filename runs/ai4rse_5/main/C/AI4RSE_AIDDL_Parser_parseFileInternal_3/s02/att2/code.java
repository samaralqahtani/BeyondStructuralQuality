public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
	initializeAiddlPath();

	try {
		File file = resolveFile(filename);
		String resolvedFilename = file.getPath();

		recordParsing(resolvedFilename);
		return parseModule(file, resolvedFilename, db, freg);
	} catch (ParseException | FileNotFoundException e) {
		reportParseFailure(filename, e);
		return null;
	}
}

private static void initializeAiddlPath() {
	if (moduleFileMap.isEmpty()) {
		loadAiddlPath();
	}
}

private static File resolveFile(final String filename) throws FileNotFoundException {
	String aiddlPath = System.getenv().getOrDefault("AIDDL_PATH", "");
	String searchPath = currentFolder + File.pathSeparator + aiddlPath;

	java.util.Optional<File> file = java.util.stream.Stream.concat(
			java.util.stream.Stream.of(filename),
			java.util.stream.Stream.of(searchPath.split(File.pathSeparator))
					.map(path -> path + "/" + filename))
			.map(File::new)
			.filter(File::exists)
			.findFirst();

	if (file.isPresent()) {
		return file.get();
	}

	parsedFiles.forEach(System.err::println);
	throw new FileNotFoundException(
			"Could not find " + filename
					+ " locally or in AIDDL_PATH ("
					+ System.getenv("AIDDL_PATH") + ")");
}

private static void recordParsing(String filename) {
	parsedFiles.add(filename);

	if (verbose) {
		System.out.println("Parsing: " + filename);
	}
}

private static Term parseModule(
		File file,
		String filename,
		Container db,
		FunctionRegistry freg) throws FileNotFoundException, ParseException {

	String previousFolder = currentFolder;
	currentFolder = file.getParent();

	try {
		Term moduleName = createParser(file).DomainDefinition(db, freg);
		registerModule(filename, file, moduleName);
		validateExpressionClosed(file);
		return moduleName;
	} finally {
		currentFolder = previousFolder;
	}
}

private static AIDDLParser createParser(File file) throws FileNotFoundException {
	try (Scanner scanner = new Scanner(file)) {
		scanner.useDelimiter("\\Z");
		InputStream input = new ByteArrayInputStream(scanner.next().getBytes());
		return new AIDDLParser(input);
	}
}

private static void registerModule(String filename, File file, Term moduleName) {
	File absoluteFile = file.getAbsoluteFile();
	modulePathMap.put(moduleName, absoluteFile.getParent() + "/");
	moduleFileMap.put(moduleName, absoluteFile.getPath());
	pathModuleMap.put(filename, moduleName);
}

private static void validateExpressionClosed(File file) throws ParseException {
	if (open) {
		throw new ParseException("Unclosed expression in: " + file);
	}
}

private static void reportParseFailure(String filename, Exception exception) {
	if (exception instanceof ParseException) {
		System.err.println("In file " + filename);
	}

	exception.printStackTrace();
	System.exit(1);
}