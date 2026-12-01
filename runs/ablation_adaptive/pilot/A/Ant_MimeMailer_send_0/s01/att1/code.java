public void send() {
    try {
        Session session = createSession();
        MimeMessage msg = createMessage(session);
        addAttachmentsToMessage(msg);
        sendMessage(session, msg);
    } catch (MessagingException | IOException e) {
        throw new BuildException(GENERIC_ERROR, e);
    }
}

private Session createSession() {
    Properties props = createMailProperties();
    Authenticator auth = createAuthenticator();
    return Session.getInstance(props, auth);
}

private Properties createMailProperties() {
    Properties props = new Properties();
    props.put("mail.smtp.host", host);
    props.put("mail.smtp.port", String.valueOf(port));
    if (SSL) {
        addSSLProvider();
        props.put("mail.smtp.socketFactory.class", SSL_FACTORY);
        props.put("mail.smtp.socketFactory.fallback", "false");
        if (isPortExplicitlySpecified()) {
            props.put("mail.smtp.socketFactory.port", String.valueOf(port));
        }
    }
    if (user != null || password != null) {
        props.put("mail.smtp.auth", "true");
    }
    if (isStartTLSEnabled()) {
        props.put("mail.smtp.starttls.enable", "true");
    }
    return props;
}

private void addSSLProvider() {
    try {
        Provider p = (Provider) Class.forName("com.sun.net.ssl.internal.ssl.Provider").newInstance();
        Security.addProvider(p);
    } catch (Exception e) {
        throw new BuildException("could not instantiate ssl security provider, check that you have JSSE in your classpath");
    }
}

private Authenticator createAuthenticator() {
    if (user != null || password != null) {
        return new SimpleAuthenticator(user, password);
    }
    return null;
}

private MimeMessage createMessage(Session session) throws MessagingException {
    MimeMessage msg = new MimeMessage(session);
    setSender(msg);
    setRecipients(msg);
    setCharset(msg);
    setSubject(msg);
    setDate(msg);
    setHeaders(msg);
    return msg;
}

private void setSender(MimeMessage msg) throws MessagingException {
    if (from.getName() == null) {
        msg.setFrom(new InternetAddress(from.getAddress()));
    } else {
        msg.setFrom(new InternetAddress(from.getAddress(), from.getName()));
    }
}

private void setRecipients(MimeMessage msg) throws MessagingException {
    msg.setReplyTo(internetAddresses(replyToList));
    msg.setRecipients(Message.RecipientType.TO, internetAddresses(toList));
    msg.setRecipients(Message.RecipientType.CC, internetAddresses(ccList));
    msg.setRecipients(Message.RecipientType.BCC, internetAddresses(bccList));
}

private void setCharset(MimeMessage msg) throws MessagingException, IOException {
    String charset = parseCharSetFromMimeType(message.getMimeType());
    if (charset == null) {
        charset = message.getCharset();
        if (charset == null) {
            charset = DEFAULT_CHARSET;
            message.setCharset(charset);
        }
    }
    StringDataSource sds = new StringDataSource();
    sds.setContentType(message.getMimeType());
    sds.setCharset(charset);
    PrintStream out = new PrintStream(sds.getOutputStream());
    message.print(out);
    out.close();
    MimeBodyPart textbody = new MimeBodyPart();
    textbody.setDataHandler(new DataHandler(sds));
}

private void setSubject(MimeMessage msg, String charset) throws MessagingException {
    if (subject != null) {
        msg.setSubject(subject, charset);
    }
}

private void setDate(MimeMessage msg) throws MessagingException {
    msg.addHeader("Date", getDate());
}

private void setHeaders(MimeMessage msg) throws MessagingException {
    if (headers != null) {
        for (Header h : headers) {
            msg.addHeader(h.getName(), h.getValue());
        }
    }
}

private void addAttachmentsToMessage(MimeMessage msg) throws MessagingException {
    MimeMultipart attachments = new MimeMultipart();
    for (File file : files) {
        MimeBodyPart body = createBodyPartFromFile(file);
        attachments.addBodyPart(body);
    }
    msg.setContent(attachments);
}

private MimeBodyPart createBodyPartFromFile(File file) throws MessagingException {
    if (!file.exists() || !file.canRead()) {
        throw new BuildException("File \"" + file.getAbsolutePath() + "\" does not exist or is not readable.");
    }
    MimeBodyPart body = new MimeBodyPart();
    FileDataSource fileData = new FileDataSource(file);
    DataHandler fileDataHandler = new DataHandler(fileData);
    body.setDataHandler(fileDataHandler);
    body.setFileName(file.getName());
    return body;
}

private void sendMessage(Session session, MimeMessage msg) throws MessagingException {
    try {
        Transport transport = session.getTransport(SSL ? "smtps" : "smtp");
        transport.connect(host, user, password);
        transport.sendMessage(msg, msg.getAllRecipients());
    } catch (SendFailedException sfe) {
        handleSendFailedException(sfe);
    }
}

private void handleSendFailedException(SendFailedException sfe) {
    if (!shouldIgnoreInvalidRecipients()) {
        throw new BuildException(GENERIC_ERROR, sfe);
    } else if (sfe.getValidSentAddresses() == null || sfe.getValidSentAddresses().length == 0) {
        throw new BuildException("Couldn't reach any recipient", sfe);
    } else {
        handleInvalidAndUnsentAddresses(sfe);
    }
}

private void handleInvalidAndUnsentAddresses(SendFailedException sfe) {
    Address[] invalid = sfe.getInvalidAddresses();
    if (invalid == null) {
        invalid = new Address[0];
    }
    for (Address address : invalid) {
        didntReach(address, "invalid", sfe);
    }
    Address[] validUnsent = sfe.getValidUnsentAddresses();
    if (validUnsent == null) {
        validUnsent = new Address[0];
    }
    for (Address address : validUnsent) {
        didntReach(address, "valid", sfe);
    }
}