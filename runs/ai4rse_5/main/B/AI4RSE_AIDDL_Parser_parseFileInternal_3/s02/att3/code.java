private static File resolveFile(String filename) throws FileNotFoundException {
	File file = new File(filename);
	if (file.exists()) {
		return file;
	}

	List<String> searchPaths = new ArrayList<>();
	searchPaths.add(currentFolder);

	String aiddlPath = System.getenv("AIDDL_PATH");
	if (aiddlPath != null) {
		Collections.addAll(searchPaths, aiddlPath.split(File.pathSeparator));
	}

	for (String path : searchPaths) {
		File candidate = new File(path, filename);
		if (candidate.exists()) {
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

private static Term parseResolvedFile(
		File file,
		Container db,
		FunctionRegistry freg) throws IOException, ParseException {
	String resolvedFilename = file.getPath();
	parsedFiles.add(resolvedFilename);

	if (verbose) {
		System.out.println("Parsing: " + resolvedFilename);
	}

	String previousFolder = currentFolder;
	currentFolder = file.getParent();

	try (InputStream input = new FileInputStream(file)) {
		Term moduleName = new AIDDLParser(input).DomainDefinition(db, freg);
		File absoluteFile = file.getAbsoluteFile();

		modulePathMap.put(moduleName, absoluteFile.getParent() + "/");
		moduleFileMap.put(moduleName, absoluteFile.getPath());
		pathModuleMap.put(resolvedFilename, moduleName);

		if (open) {
			throw new ParseException("Unclosed expression in: " + file);
		}

		return moduleName;
	} finally {
		currentFolder = previousFolder;
	}
}

public static Term parseFileInternal(
		String filename,
		Container db,
		FunctionRegistry freg) {
	if (moduleFileMap.isEmpty()) {
		loadAiddlPath();
	}

	String resolvedFilename = filename;

	try {
		File file = resolveFile(filename);
		resolvedFilename = file.getPath();
		return parseResolvedFile(file, db, freg);
	} catch (ParseException exception) {
		System.err.println("In file " + resolvedFilename);
		exception.printStackTrace();
		System.exit(1);
	} catch (IOException exception) {
		exception.printStackTrace();
		System.exit(1);
	}

	return null;
}