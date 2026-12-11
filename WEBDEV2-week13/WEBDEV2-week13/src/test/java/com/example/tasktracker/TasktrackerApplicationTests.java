package com.example.tasktracker;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class TasktrackerApplicationTests {

	@Autowired
	private WebApplicationContext context;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
	}

	@Test
	void listAndEmptyStateWork() throws Exception {
		mockMvc.perform(get("/tasks"))
				.andExpect(status().isOk())
				.andExpect(view().name("task-list"))
				.andExpect(content().string(containsString("Task Tracker")));
	}

	@Test
	void newFormAndValidationErrorsWork() throws Exception {
		mockMvc.perform(get("/tasks/new"))
				.andExpect(status().isOk())
				.andExpect(view().name("task-form"));

		mockMvc.perform(post("/tasks")
						.param("title", "A")
						.param("description", "Too short title"))
				.andExpect(status().isOk())
				.andExpect(view().name("task-form"))
				.andExpect(model().attributeHasFieldErrors("task", "title"));
	}

	@Test
	void createAndViewDetailWork() throws Exception {
		mockMvc.perform(post("/tasks")
						.param("title", "Submit Prelim Lab")
						.param("description", "Verify Thymeleaf views and validation"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/tasks"));

		mockMvc.perform(get("/tasks/1"))
				.andExpect(status().isOk())
				.andExpect(view().name("task-detail"))
				.andExpect(content().string(containsString("Submit Prelim Lab")));
	}

	@Test
	void missingTaskReturnsFriendlyNotFoundPage() throws Exception {
		mockMvc.perform(get("/tasks/999"))
				.andExpect(status().isOk())
				.andExpect(view().name("error/not-found"))
				.andExpect(content().string(containsString("Task with ID 999 was not found.")));
	}
}
