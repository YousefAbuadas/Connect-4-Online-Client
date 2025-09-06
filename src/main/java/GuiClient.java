
import java.util.HashMap;
import java.util.Optional;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import javafx.geometry.Pos;

public class GuiClient extends Application{

	
	TextField c1;
	Button b1;
	HashMap<String, Scene> sceneMap;
	VBox clientBox;
	Client clientConnection;

	HBox fields;

	ComboBox<Integer> listUsers;
	ListView<String> listItems;

	ListView<String> sessionListView = new ListView<>();
	Button[][] boardButtons = new Button[6][7]; // 6 rows x 7 columns

	
	
	public static void main(String[] args) {
		launch(args);
	}

	@Override
	public void start(Stage primaryStage) throws Exception {
		clientConnection = new Client(data->{
				Platform.runLater(()->{ //updates gui
					switch (data.type){
						case NEWUSER: // when new user connects to server
							listUsers.getItems().add(data.recipient);
							listItems.getItems().add(data.recipient + " has joined!");
							break;
						case DISCONNECT: // when user disconnects from server
							listUsers.getItems().remove(data.recipient);
							listItems.getItems().add(data.recipient + " has disconnected!");
							break;
						case TEXT:
							if (data.message.contains("Username already taken")) { //if user enters duplicate username
								// Prompt again for usernname
								TextInputDialog usernameDialog = new TextInputDialog();
								usernameDialog.setHeaderText("Username already taken. Enter a new username:");
								Optional<String> result = usernameDialog.showAndWait();
								result.ifPresent(name -> {
									clientConnection.send(new Message(MessageType.USERNAME, name)); // sends username to server
								});
							} else {
								listItems.getItems().add(data.message); // adds message to chat
							}
							break;
						case STARTGAME: // initiate game start
							listItems.getItems().add(data.message); // display player roles
							clearBoard();
							break;
						case MOVE:
							updateBoard(data.message); // updates board when a move is made
							break;
						case PLAYAGAIN: // enables replaying game in one session
							showPlayAgainPrompt();
							break;
						case SESSIONLIST: // updates current list of all sessions
							updateSessionList(data.message);
							break;

					}
			});
		});
							
		clientConnection.start();

		//first popup that asks for user to enter a unique username
		TextInputDialog usernameDialog = new TextInputDialog();
		usernameDialog.setHeaderText("Enter your username:");
		Optional<String> result = usernameDialog.showAndWait();
		result.ifPresent(name -> {
			clientConnection.send(new Message(MessageType.USERNAME, name));
		});


		// event to allow user to join Session by clicking on session
		sessionListView.setOnMouseClicked(event -> {
			String selected = sessionListView.getSelectionModel().getSelectedItem();
			if (selected != null) {
				int sessionIndex = parseSessionIndex(selected);
				clientConnection.send(new Message(MessageType.TEXT, "JOINSESSION " + sessionIndex));
			}
		});


		//listUsers = new ComboBox<Integer>();
		//listUsers.getItems().add(-1);
		//listUsers.setValue(-1);
		listItems = new ListView<String>();

		
		c1 = new TextField();
		c1.setPromptText("Enter message");
		b1 = new Button("Send");
		fields = new HBox(b1);
		//b1.setOnAction(e->{clientConnection.send(new Message(listUsers.getValue(), c1.getText())); c1.clear();});

		// when user clicks column, send data to server to update board
		b1.setOnAction(e -> {
			String input = c1.getText();
			if (input.startsWith("MOVE")) { // if input is a number (column number)
				clientConnection.send(new Message(MessageType.MOVE, input));
			} else {
				clientConnection.send(new Message(MessageType.TEXT, input));
			}
			c1.clear();
		});

		// create session button to add a session
		Button createSessionButton = new Button("Create New Session");
		createSessionButton.setOnAction(e -> {
			clientConnection.send(new Message(MessageType.TEXT, "CREATESESSION"));
		});


		clientBox = new VBox(10, c1,fields,listItems);
		clientBox.setStyle("-fx-background-color: blue;"+"-fx-font-family: 'serif';");

		VBox root = new VBox(10); // 10px spacing
		root.setStyle("-fx-background-color: blue;");
		root.setPadding(new Insets(10));

		// game board
		GridPane boardGrid = new GridPane();
		boardGrid.setStyle("-fx-background-color: blue;");
		buildBoard(boardGrid);

		Label sessionLabel = new Label("Click on session below to join game:");
		sessionLabel.setStyle("-fx-text-fill: white;");
		// Add all to root
		root.getChildren().addAll(clientBox, boardGrid, sessionLabel, sessionListView, createSessionButton);



		//exit handler
		primaryStage.setOnCloseRequest(new EventHandler<WindowEvent>() {
            @Override
            public void handle(WindowEvent t) {
                Platform.exit();
                System.exit(0);
            }
        });

		//set and show scene
		primaryStage.setScene(new Scene(root, 600, 800));
		primaryStage.setTitle("Client");
		primaryStage.show();
		
	}

	private void buildBoard(GridPane boardGrid) {
		int rows = 6;
		int cols = 7;

		for (int r = 0; r < rows; r++) {
			for (int c = 0; c < cols; c++) {
				Button cell = new Button();
				cell.setPrefSize(80, 80); // Size of each cell
				cell.setStyle(
						"-fx-background-radius: 50%; " +
								"-fx-min-width: 80px; " +
								"-fx-min-height: 80px; " +
								"-fx-max-width: 80px; " +
								"-fx-max-height: 80px; " +
								"-fx-background-color: white;"
				);

				int colToSend = c;

				//user clicks column, server updates board for other player
				cell.setOnAction(e -> {
					// Send MOVE to server when clicked
					clientConnection.send(new Message(MessageType.MOVE, "MOVE " + colToSend));
				});

				boardGrid.add(cell, c, r);
				boardButtons[r][c] = cell; // saves the button into the array
			}
		}
	}

	private void updateBoard(String moveMessage) {
		try {
			String[] parts = moveMessage.split(" ");
			int row = Integer.parseInt(parts[1]);
			int col = Integer.parseInt(parts[2]);
			int playerNum = Integer.parseInt(parts[3]);

			Button cell = boardButtons[row][col];
			if (playerNum == 1) { // player 1 has red chip
				cell.setStyle(
						"-fx-background-radius: 50%; " +
						"-fx-min-width: 80px; " +
						"-fx-min-height: 80px; " +
						"-fx-max-width: 80px; " +
						"-fx-max-height: 80px; " +
						"-fx-background-color: red;");
			} else if (playerNum == 2) { //player 2 has yellow chip
				cell.setStyle(
						"-fx-background-radius: 50%; " +
						"-fx-min-width: 80px; " +
						"-fx-min-height: 80px; " +
						"-fx-max-width: 80px; " +
						"-fx-max-height: 80px; " +
						"-fx-background-color: yellow;");
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}


	private void showPlayAgainPrompt() {
		// prompts user to either click yes or no
		Stage promptStage = new Stage();
		VBox root = new VBox(10);
		Label prompt = new Label("Game over. Play again?");
		Button yesButton = new Button("Yes");
		Button noButton = new Button("No");

		yesButton.setOnAction(e -> { // if both press yes, start the game over
			clientConnection.send(new Message(MessageType.MOVE, "PLAYAGAIN YES"));
			promptStage.close();
		});

		noButton.setOnAction(e -> { // if one click no, end session
			clientConnection.send(new Message(MessageType.MOVE, "PLAYAGAIN NO"));
			promptStage.close();
		});

		root.getChildren().addAll(prompt, yesButton, noButton);
		root.setPadding(new Insets(20));
		root.setAlignment(Pos.CENTER);

		promptStage.setScene(new Scene(root, 200, 150));
		promptStage.show();
	}

	private void clearBoard() {
		for (int r = 0; r < 6; r++) {
			for (int c = 0; c < 7; c++) {
				boardButtons[r][c].setStyle( // sets all cells white to simulate emptying of board
						"-fx-background-radius: 50%; " +
								"-fx-min-width: 80px; " +
								"-fx-min-height: 80px; " +
								"-fx-max-width: 80px; " +
								"-fx-max-height: 80px; " +
								"-fx-background-color: white;"
				);
			}
		}
	}

	private void updateSessionList(String sessionData) { // updates session list anytime a session is created or ended
		sessionListView.getItems().clear();
		String[] lines = sessionData.split("\n");
		for (String line : lines) {
			if (!line.isEmpty()) {
				sessionListView.getItems().add(line);
			}
		}
	}

	private int parseSessionIndex(String text) {
		try {
			String[] parts = text.split(" ");
			return Integer.parseInt(parts[1].replace(":", ""));
		} catch (Exception e) {
			return -1; // Error parsing
		}
	}




}
