public void printElementDecl(PrintWriter out, Project p, String name, Class<?> element) {
    if (visited.containsKey(name)) {
        return;
    }
    visited.put(name, "");

    IntrospectionHelper ih = getIntrospectionHelper(p, element);
    if (ih == null) {
        return;
    }

    StringBuilder sb = new StringBuilder();
    printElementDefinition(out, name, element, ih, sb);
    printAttributes(out, name, ih, sb);
    printNestedElements(out, p, ih, sb);
}

private IntrospectionHelper getIntrospectionHelper(Project p, Class<?> element) {
    try {
        return IntrospectionHelper.getHelper(p, element);
    } catch (Throwable t) {
        return null; // Failed to load the class properly
    }
}

private void printElementDefinition(PrintWriter out, String name, Class<?> element, IntrospectionHelper ih, StringBuilder sb) {
    sb.append("<!ELEMENT ").append(name).append(" ");

    if (org.apache.tools.ant.types.Reference.class.equals(element)) {
        sb.append("EMPTY>").append(LINE_SEP)
          .append("<!ATTLIST ").append(name).append(LINE_SEP)
          .append("          id ID #IMPLIED").append(LINE_SEP)
          .append("          refid IDREF #IMPLIED").append(">").append(LINE_SEP);
        out.println(sb);
        return;
    }

    Vector<String> nestedElements = getNestedElements(ih, element);
    appendElementContent(sb, nestedElements);
    out.println(sb);
}

private Vector<String> getNestedElements(IntrospectionHelper ih, Class<?> element) {
    Vector<String> nestedElements = new Vector<>();
    if (ih.supportsCharacters()) {
        nestedElements.addElement("#PCDATA");
    }
    if (TaskContainer.class.isAssignableFrom(element)) {
        nestedElements.addElement(TASKS);
    }
    Enumeration<?> e = ih.getNestedElements();
    while (e.hasMoreElements()) {
        nestedElements.addElement((String) e.nextElement());
    }
    return nestedElements;
}

private void appendElementContent(StringBuilder sb, Vector<String> nestedElements) {
    if (nestedElements.isEmpty()) {
        sb.append("EMPTY");
    } else {
        sb.append("(");
        for (int i = 0; i < nestedElements.size(); i++) {
            if (i != 0) {
                sb.append(" | ");
            }
            sb.append(nestedElements.elementAt(i));
        }
        sb.append(")");
        if (nestedElements.size() > 1 || !nestedElements.elementAt(0).equals("#PCDATA")) {
            sb.append("*");
        }
    }
    sb.append(">");
}

private void printAttributes(PrintWriter out, String name, IntrospectionHelper ih, StringBuilder sb) {
    sb.setLength(0); // Clear the StringBuilder
    sb.append("<!ATTLIST ").append(name).append(LINE_SEP)
      .append("          id ID #IMPLIED");

    Enumeration<String> attributes = ih.getAttributes();
    while (attributes.hasMoreElements()) {
        String attrName = attributes.nextElement();
        if ("id".equals(attrName)) {
            continue;
        }
        appendAttributeDefinition(sb, attrName, ih);
    }
    sb.append(">").append(LINE_SEP);
    out.println(sb);
}

private void appendAttributeDefinition(StringBuilder sb, String attrName, IntrospectionHelper ih) {
    sb.append(LINE_SEP).append("          ").append(attrName).append(" ");
    Class<?> type = ih.getAttributeType(attrName);

    if (isBooleanType(type)) {
        sb.append(BOOLEAN).append(" ");
    } else if (Reference.class.isAssignableFrom(type)) {
        sb.append("IDREF ");
    } else if (EnumeratedAttribute.class.isAssignableFrom(type)) {
        appendEnumeratedAttribute(sb, type);
    } else if (isEnumType(type)) {
        appendEnumAttribute(sb, type);
    } else {
        sb.append("CDATA ");
    }
    sb.append("#IMPLIED");
}

private boolean isBooleanType(Class<?> type) {
    return type.equals(Boolean.class) || type.equals(Boolean.TYPE);
}

private boolean isEnumType(Class<?> type) {
    return type.getSuperclass() != null && type.getSuperclass().getName().equals("java.lang.Enum");
}

private void appendEnumeratedAttribute(StringBuilder sb, Class<?> type) {
    try {
        EnumeratedAttribute ea = (EnumeratedAttribute) type.newInstance();
        String[] values = ea.getValues();
        if (values == null || values.length == 0 || !areNmtokens(values)) {
            sb.append("CDATA ");
        } else {
            sb.append("(");
            for (int i = 0; i < values.length; i++) {
                if (i != 0) {
                    sb.append(" | ");
                }
                sb.append(values[i]);
            }
            sb.append(") ");
        }
    } catch (InstantiationException | IllegalAccessException e) {
        sb.append("CDATA ");
    }
}

private void appendEnumAttribute(StringBuilder sb, Class<?> type) {
    try {
        Object[] values = (Object[]) type.getMethod("values").invoke(null);
        if (values.length == 0) {
            sb.append("CDATA ");
        } else {
            sb.append("(");
            for (int i = 0; i < values.length; i++) {
                if (i != 0) {
                    sb.append(" | ");
                }
                sb.append(type.getMethod("name").invoke(values[i]));
            }
            sb.append(") ");
        }
    } catch (Exception e) {
        sb.append("CDATA ");
    }
}

private void printNestedElements(PrintWriter out, Project p, IntrospectionHelper ih, StringBuilder sb) {
    Vector<String> nestedElements = getNestedElements(ih, ih.getClass());
    for (String nestedName : nestedElements) {
        if (!"#PCDATA".equals(nestedName) && !TASKS.equals(nestedName) && !TYPES.equals(nestedName)) {
            printElementDecl(out, p, nestedName, ih.getElementType(nestedName));
        }
    }
}