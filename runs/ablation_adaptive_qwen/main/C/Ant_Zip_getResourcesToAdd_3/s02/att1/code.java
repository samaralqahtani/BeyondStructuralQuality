protected ArchiveState getResourcesToAdd(FileSet[] filesets,
                                             File zipFile,
                                             boolean needsUpdate)
        throws BuildException
{

        Resource[][] initialResources = grabResources(filesets);
        if (isEmpty(initialResources)) {
            return handleEmptyResources(zipFile, needsUpdate, initialResources);
        }

        // initialResources is not empty

        if (!zipFile.exists() || (needsUpdate && !doUpdate)) {
            // we are recreating the archive, need all resources
            return new ArchiveState(true, initialResources);
        }

        validateNoSelfInclusion(filesets, initialResources, zipFile);
        
        return processResourceUpdates(filesets, initialResources, needsUpdate);
    }

    private ArchiveState handleEmptyResources(File zipFile, boolean needsUpdate, 
                                              Resource[][] initialResources) {
        if (Boolean.FALSE.equals(haveNonFileSetResourcesToAdd.get())) {
            if (needsUpdate && doUpdate) {
                return new ArchiveState(true, initialResources);
            }

            if (emptyBehavior.equals("skip")) {
                logSkipMessage(zipFile);
            } else if (emptyBehavior.equals("fail")) {
                throw new BuildException("Cannot create " + archiveType
                                         + " archive " + zipFile
                                         + ": no files were included.",
                                         getLocation());
            } else {
                // Create.
                if (!zipFile.exists())  {
                    needsUpdate = true;
                }
            }
        }

        // either there are non-fileset resources or we
        // (re-)create the archive anyway
        return new ArchiveState(needsUpdate, initialResources);
    }

    private void logSkipMessage(File zipFile) {
        if (doUpdate) {
            logWhenWriting(archiveType + " archive " + zipFile
                           + " not updated because no new files were"
                           + " included.", Project.MSG_VERBOSE);
        } else {
            logWhenWriting("Warning: skipping " + archiveType
                           + " archive " + zipFile
                           + " because no files were included.",
                           Project.MSG_WARN);
        }
    }

    private void validateNoSelfInclusion(FileSet[] filesets, 
                                         Resource[][] initialResources, 
                                         File zipFile) {
        for (int i = 0; i < filesets.length; i++) {
            if (!(fileset instanceof ZipFileSet)
                || ((ZipFileSet) fileset).getSrc(getProject()) == null) {
                File base = filesets[i].getDir(getProject());

                for (int j = 0; j < initialResources[i].length; j++) {
                    File resourceAsFile =
                        FILE_UTILS.resolveFile(base,
                                              initialResources[i][j].getName());
                    if (resourceAsFile.equals(zipFile)) {
                        throw new BuildException("A zip file cannot include "
                                                 + "itself", getLocation());
                    }
                }
            }
        }
    }

    private ArchiveState processResourceUpdates(FileSet[] filesets,
                                                Resource[][] initialResources,
                                                boolean needsUpdate) {
        Resource[][] newerResources = new Resource[filesets.length][];

        for (int i = 0; i < filesets.length; i++) {
            if (initialResources[i].length == 0) {
                newerResources[i] = new Resource[] {};
                continue;
            }

            FileNameMapper myMapper = createMapperForFileSet(filesets[i]);
            
            newerResources[i] = selectOutOfDateResources(initialResources[i],
                                                         myMapper);
            needsUpdate = needsUpdate || (newerResources[i].length > 0);

            if (needsUpdate && !doUpdate) {
                // we will return initialResources anyway, no reason
                // to scan further.
                break;
            }
        }

        if (needsUpdate && !doUpdate) {
            // we are recreating the archive, need all resources
            return new ArchiveState(true, initialResources);
        }

        return new ArchiveState(needsUpdate, newerResources);
    }

    private FileNameMapper createMapperForFileSet(FileSet fileset) {
        FileNameMapper myMapper = new IdentityMapper();
        if (fileset instanceof ZipFileSet) {
            ZipFileSet zfs = (ZipFileSet) fileset;
            if (zfs.getFullpath(getProject()) != null
                && !zfs.getFullpath(getProject()).equals("")) {
                // in this case all files from origin map to
                // the fullPath attribute of the zipfileset at
                // destination
                MergingMapper fm = new MergingMapper();
                fm.setTo(zfs.getFullpath(getProject()));
                myMapper = fm;

            } else if (zfs.getPrefix(getProject()) != null
                       && !zfs.getPrefix(getProject()).equals("")) {
                GlobPatternMapper gm = new GlobPatternMapper();
                gm.setFrom("*");
                String prefix = zfs.getPrefix(getProject());
                if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
                    prefix += "/";
                }
                gm.setTo(prefix + "*");
                myMapper = gm;
            }
        }
        return myMapper;
    }