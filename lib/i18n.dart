/// The two languages of the phone app, side by side at the point of use, as the Java app wrote them.
bool english = false;

String t(String ar, String en) => english ? en : ar;
