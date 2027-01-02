/* Classes sharing a message contract still carry their exact binary name.
 * Constructor arities are checked before emitting the call. */
struct IoErrorType {
  const char *name, *family, *arities;
};

static const IoErrorType *io_error_type(const char *name) {
  static const IoErrorType types[] = {
      {"java.io.InterruptedIOException", "message", "01"},
      {"java.io.InvalidClassException", "class", "123"},
      {"java.io.UncheckedIOException", "wrapped", "12"},
      {"java.io.WriteAbortedException", "aborted", "2"},
      {"java.net.SocketTimeoutException", "message", "01"},
      {"java.net.HttpRetryException", "retry", "23"},
      {"java.net.URISyntaxException", "syntax", "23"},
      {"java.nio.charset.CoderMalfunctionError", "coder", "1"},
      {"java.nio.charset.IllegalCharsetNameException", "message", "1"},
      {"java.nio.charset.UnsupportedCharsetException", "message", "1"},
      {"java.nio.charset.MalformedInputException", "length", "1"},
      {"java.nio.charset.UnmappableCharacterException", "length", "1"},
      {"java.nio.file.InvalidPathException", "syntax", "23"},
      {"java.nio.file.DirectoryIteratorException", "wrapped", "1"},
      {"java.nio.file.FileSystemException", "file", "13"},
      {"java.nio.file.AccessDeniedException", "file", "13"},
      {"java.nio.file.AtomicMoveNotSupportedException", "file", "3"},
      {"java.nio.file.DirectoryNotEmptyException", "file", "1"},
      {"java.nio.file.FileAlreadyExistsException", "file", "13"},
      {"java.nio.file.FileSystemLoopException", "file", "1"},
      {"java.nio.file.NoSuchFileException", "file", "13"},
      {"java.nio.file.NotDirectoryException", "file", "1"},
      {"java.nio.file.NotLinkException", "file", "13"},
      {"java.nio.file.attribute.UserPrincipalNotFoundException", "principal", "1"},
      {"java.rmi.AccessException", "remote", "12"},
      {"java.rmi.ConnectException", "remote", "12"},
      {"java.rmi.ConnectIOException", "remote", "12"},
      {"java.rmi.MarshalException", "remote", "12"},
      {"java.rmi.NoSuchObjectException", "remote", "1"},
      {"java.rmi.RemoteException", "remote", "012"},
      {"java.rmi.RMISecurityException", "message", "12"},
      {"java.rmi.ServerError", "remote", "2"},
      {"java.rmi.ServerException", "remote", "12"},
      {"java.rmi.ServerRuntimeException", "remote", "2"},
      {"java.rmi.StubNotFoundException", "remote", "12"},
      {"java.rmi.UnexpectedException", "remote", "12"},
      {"java.rmi.UnknownHostException", "remote", "12"},
      {"java.rmi.UnmarshalException", "remote", "12"},
      {"java.rmi.server.ExportException", "remote", "12"},
      {"java.rmi.server.ServerCloneException", "remote", "12"},
      {"java.rmi.server.SkeletonMismatchException", "remote", "1"},
      {"java.rmi.server.SkeletonNotFoundException", "remote", "12"},
      {"java.rmi.server.SocketSecurityException", "remote", "12"},
      {"javax.management.remote.JMXProviderException", "chained", "012"},
      {"javax.management.remote.JMXServerErrorException", "chained", "2"}};
  if (strncmp(name, "java", 4) ||
      (!strstr(name, "Exception") && !strstr(name, "Error"))) {
    return NULL;
  }
  for (size_t i = 0; i < sizeof types / sizeof *types; i++) {
    if (!strcmp(name, types[i].name)) {
      return &types[i];
    }
  }
  return NULL;
}
