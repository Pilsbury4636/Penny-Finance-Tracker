package com.penuel.finance.category;

import static com.penuel.finance.TestLogin.asUser;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import com.penuel.finance.WebTestConfig;
import com.penuel.finance.users.User;

/** The user id and category id are different on purpose, so swapping them fails a test. */
@WebMvcTest(CategoryController.class)
@Import(WebTestConfig.class)
class CategoryControllerTest {

    private static final Long USER_ID = 7L;
    private static final Long CATEGORY_ID = 42L;

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private CategoryService categoryService;

    private static Category food() {
        Category category = new Category(new User("penny", "penny@example.com", "test-hash"), "Food");
        ReflectionTestUtils.setField(category, "id", CATEGORY_ID);
        return category;
    }

    @Test
    void createReturns201() throws Exception {
        when(categoryService.create(USER_ID, "Food")).thenReturn(food());

        mvc.perform(post("/api/categories").with(asUser(USER_ID))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Food\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.name").value("Food"));
    }

    @Test
    void createAndRenameRejectInvalidNames() throws Exception {
        String tooLong = "{\"name\": \"" + "a".repeat(51) + "\"}";

        mvc.perform(post("/api/categories").with(asUser(USER_ID))
                        .contentType(MediaType.APPLICATION_JSON).content(tooLong))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/categories/42").with(asUser(USER_ID))
                        .contentType(MediaType.APPLICATION_JSON).content(tooLong))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(categoryService);
    }

    @Test
    void listReturnsCategories() throws Exception {
        when(categoryService.listForUser(USER_ID)).thenReturn(List.of(food()));

        mvc.perform(get("/api/categories").with(asUser(USER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Food"));
    }

    @Test
    void getReturnsCategory() throws Exception {
        when(categoryService.get(CATEGORY_ID, USER_ID)).thenReturn(food());

        mvc.perform(get("/api/categories/42").with(asUser(USER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(42));
    }

    @Test
    void renameReturns204() throws Exception {
        mvc.perform(patch("/api/categories/42").with(asUser(USER_ID))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Groceries\"}"))
                .andExpect(status().isNoContent());
        verify(categoryService).rename(CATEGORY_ID, USER_ID, "Groceries");
    }

    @Test
    void deleteReturns204() throws Exception {
        mvc.perform(delete("/api/categories/42").with(asUser(USER_ID))).andExpect(status().isNoContent());
        verify(categoryService).delete(CATEGORY_ID, USER_ID);
    }
}
