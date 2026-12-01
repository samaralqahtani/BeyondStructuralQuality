public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
	if (moduleFileMap.isEmpty()) {
		loadAiddlPath();
	}

	final String requestedFilename = filename;
	final String aiddlPath = System.getenv("AIDDL_PATH");

	try {
		java.util.stream.Stream<File> localCandidates =
				java.util.stream.Stream.of(
						new File(requestedFilename),
						new File(String.valueOf(currentFolder) + "/" + requestedFilename));

		java.util.stream.Stream<File> pathCandidates =
				java.util.Arrays.stream(
						java.util.Objects.toString(aiddlPath, "")
								.split(java.util.regex.Pattern.quote(File.pathSeparator)))
						.map(path -> new File(path + "/" + requestedFilename));

		File file = java.util.stream.Stream.concat(localCandidates, pathCandidates)
				.filter(File::exists)
				.findFirst()
				.orElseThrow(() -> {
					parsedFiles.forEach(System.err::println);
					return new FileNotFoundException(
							"Could not find " + requestedFilename
									+ " locally or in AIDDL_PATH (" + aiddlPath + ")");
				});

		filename = file.getPath();
		parsedFiles.add(filename);

		if (verbose) {
			System.out.println("Parsing: " + filename);
		}

		String content;
		try (Scanner scanner = new Scanner(file)) {
			scanner.useDelimiter("\\Z");
			content = scanner.next();
		}

		String previousFolder = currentFolder;
		currentFolder = file.getParent();

		try {
			InputStream input = new ByteArrayInputStream(content.getBytes());
			AIDDLParser parser = new AIDDLParser(input);
			Term moduleName = parser.DomainDefinition(db, freg);

			File absoluteFile = file.getAbsoluteFile();
			modulePathMap.put(moduleName, absoluteFile.getParent() + "/");
			moduleFileMap.put(moduleName, absoluteFile.getPath());
			pathModuleMap.put(filename, moduleName);

			if (open) {
				throw new ParseException("Unclosed expression in: " + file);
			}

			return moduleName;
		} finally {
			currentFolder = previousFolder;
		}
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