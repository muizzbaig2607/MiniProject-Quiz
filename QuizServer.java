import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Paths;

// ---------- Main class ----------
public class QuizServer {
    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", new HomeHandler());
        server.createContext("/quiz", new QuizHandler());
        server.createContext("/result", new ResultHandler());
        server.start();
        System.out.println("Server started. Open: http://localhost:8080");
    }
}

// ---------- Question class ----------
class Question {
    String text;
    String[] options;
    int answer;

    Question(String text, String[] options, int answer) {
        this.text = text;
        this.options = options;
        this.answer = answer;
    }
}

// ---------- Question bank ----------
class QuestionBank {
    Question[] questions = new Question[5];

    QuestionBank() {
        questions[0] = new Question("Which keyword is used for inheritance?",
                new String[]{"implements", "extends", "inherits", "super"}, 2);
        questions[1] = new Question("Which is not a primitive type?",
                new String[]{"int", "boolean", "String", "char"}, 3);
        questions[2] = new Question("Which keyword refers to the current object?",
                new String[]{"super", "this", "new", "final"}, 2);
        questions[3] = new Question("Which loop runs at least once?",
                new String[]{"for", "while", "do-while", "for-each"}, 3);
        questions[4] = new Question("Which method is the entry point of a Java program?",
                new String[]{"start()", "run()", "main()", "init()"}, 3);
    }
}

// ---------- Page class (parent) ----------
class Page {
    String body() {
        return "";
    }

    String build() {
        return "<html><head><title>Online Quiz</title>"
                + "<link rel=\"stylesheet\" href=\"style.css\"></head>"
                + "<body><div class=\"box\"><h1>Online Quiz</h1>"
                + body()
                + "</div></body></html>";
    }

    String getName(String query) {
        String name = "Student";
        if (query == null) {
            return name;
        }
        String[] parts = query.split("&");
        for (int i = 0; i < parts.length; i++) {
            String[] pair = parts[i].split("=");
            if (pair.length == 2 && pair[0].equals("name")) {
                name = pair[1].replace("+", " ").replace("<", "").replace("\"", "");
            }
        }
        return name;
    }
}

// ---------- QuizPage extends Page ----------
class QuizPage extends Page {
    QuestionBank bank = new QuestionBank();
    String name;

    QuizPage(String query) {
        name = getName(query);
    }

    String body() {
        String html = "<p>Hello " + name + ", choose the correct answers.</p>";
        html += "<form action=\"/result\" method=\"get\">";
        html += "<input type=\"hidden\" name=\"name\" value=\"" + name + "\">";

        for (int i = 0; i < bank.questions.length; i++) {
            Question q = bank.questions[i];
            html += "<h3>" + (i + 1) + ". " + q.text + "</h3>";
            for (int j = 0; j < 4; j++) {
                html += "<label><input type=\"radio\" name=\"q" + i + "\" value=\"" + (j + 1) + "\"> "
                        + q.options[j] + "</label><br>";
            }
        }

        html += "<br><button type=\"submit\">Submit</button></form>";
        return html;
    }
}

// ---------- ResultPage extends Page ----------
class ResultPage extends Page {
    QuestionBank bank = new QuestionBank();
    String name;
    int[] given = new int[5];

    ResultPage(String query) {
        name = getName(query);
        if (query == null) {
            return;
        }
        String[] parts = query.split("&");
        for (int i = 0; i < parts.length; i++) {
            String[] pair = parts[i].split("=");
            if (pair.length == 2 && pair[0].startsWith("q")) {
                int n = Integer.parseInt(pair[0].substring(1));
                given[n] = Integer.parseInt(pair[1]);
            }
        }
    }

    String body() {
        int score = 0;
        String review = "";

        for (int i = 0; i < bank.questions.length; i++) {
            Question q = bank.questions[i];
            if (given[i] == q.answer) {
                score++;
                review += "<p class=\"right\">Q" + (i + 1) + ": Correct</p>";
            } else {
                review += "<p class=\"wrong\">Q" + (i + 1) + ": Wrong (Correct answer: "
                        + q.options[q.answer - 1] + ")</p>";
            }
        }

        String html = "<h2>Well done " + name + "!</h2>";
        html += "<h2>Score: " + score + "/" + bank.questions.length + "</h2>";
        html += review;
        html += "<br><a href=\"/\">Try Again</a>";
        return html;
    }
}

// ---------- Handlers (interface HttpHandler) ----------
class Sender {
    static void send(HttpExchange ex, String text, String type) throws java.io.IOException {
        byte[] data = text.getBytes("UTF-8");
        ex.getResponseHeaders().add("Content-Type", type + "; charset=UTF-8");
        ex.sendResponseHeaders(200, data.length);
        OutputStream os = ex.getResponseBody();
        os.write(data);
        os.close();
    }
}

class HomeHandler implements HttpHandler {
    public void handle(HttpExchange ex) throws java.io.IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/style.css")) {
            Sender.send(ex, new String(Files.readAllBytes(Paths.get("style.css"))), "text/css");
        } else {
            Sender.send(ex, new String(Files.readAllBytes(Paths.get("index.html"))), "text/html");
        }
    }
}

class QuizHandler implements HttpHandler {
    public void handle(HttpExchange ex) throws java.io.IOException {
        QuizPage page = new QuizPage(ex.getRequestURI().getQuery());
        Sender.send(ex, page.build(), "text/html");
    }
}

class ResultHandler implements HttpHandler {
    public void handle(HttpExchange ex) throws java.io.IOException {
        ResultPage page = new ResultPage(ex.getRequestURI().getQuery());
        Sender.send(ex, page.build(), "text/html");
    }
}
