package com.seha.springmvc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.seha.springmvc.models.CollegeStudent;
import com.seha.springmvc.models.MathGrade;
import com.seha.springmvc.repository.HistoryGradesDao;
import com.seha.springmvc.repository.MathGradesDao;
import com.seha.springmvc.repository.ScienceGradesDao;
import com.seha.springmvc.repository.StudentDao;
import com.seha.springmvc.service.StudentAndGradeService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.Optional;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@TestPropertySource("/application-test.properties")
@AutoConfigureMockMvc
@SpringBootTest
@Transactional
public class GradeBookControllerTest {

    private static MockHttpServletRequest request;

    @PersistenceContext
    private EntityManager entityManager;

    @Mock
    StudentAndGradeService studentCreateServiceMock;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private StudentDao studentDao;

    @Autowired
    private MathGradesDao mathGradesDao;

    @Autowired
    private ScienceGradesDao scienceGradesDao;

    @Autowired
    private HistoryGradesDao historyGradesDao;

    @Autowired
    private StudentAndGradeService studentService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CollegeStudent student;


    @Value("${sql.script.create.student}")
    private String sqlAddStudent;

    @Value("${sql.script.create.math.grade}")
    private String sqlAddMathGrade;

    @Value("${sql.script.create.science.grade}")
    private String sqlAddScienceGrade;

    @Value("${sql.script.create.history.grade}")
    private String sqlAddHistoryGrade;

    @Value("${sql.script.delete.student}")
    private String sqlDeleteStudent;

    @Value("${sql.script.delete.math.grade}")
    private String sqlDeleteMathGrade;

    @Value("${sql.script.delete.science.grade}")
    private String sqlDeleteScienceGrade;

    @Value("${sql.script.delete.history.grade}")
    private String sqlDeleteHistoryGrade;


    public final static MediaType APPLICATION_JSON_UTF8 = MediaType.APPLICATION_JSON;


    @BeforeAll
    public static void setup(){
        request = new MockHttpServletRequest();
        request.setParameter("firstname","John");
        request.setParameter("lastname","Marston");
        request.setParameter("emailAddress","marston@seha.com");
    }

    @BeforeEach
    public void setupDatabase() {
        jdbc.execute(sqlAddStudent);
        jdbc.execute(sqlAddMathGrade);
        jdbc.execute(sqlAddScienceGrade);
        jdbc.execute(sqlAddHistoryGrade);
    }

    @AfterEach
    public void setupAfterTransaction() {
        jdbc.execute(sqlDeleteStudent);
        jdbc.execute(sqlDeleteMathGrade);
        jdbc.execute(sqlDeleteScienceGrade);
        jdbc.execute(sqlDeleteHistoryGrade);
    }

    @Test
    public void getStudentsHttpRequest() throws Exception{

        student.setFirstname("Arthur");
        student.setLastname("Morgan");
        student.setEmailAddress("morgan@seha.com");

        entityManager.persist(student);
        entityManager.flush();

        mockMvc.perform(MockMvcRequestBuilders.get("/"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(APPLICATION_JSON_UTF8))
                .andExpect(jsonPath("$", hasSize(2))
        );
    }

    @Test
    public void createStudentHttpRequest() throws Exception{

        student.setFirstname("Arthur");
        student.setLastname("Morgan");
        student.setEmailAddress("morgan@seha.com");

        mockMvc.perform(MockMvcRequestBuilders.post("/")
                .contentType(APPLICATION_JSON_UTF8)
                .content(objectMapper.writeValueAsBytes(student))
        ).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));

        CollegeStudent student1 = studentDao.findByEmailAddress("morgan@seha.com");

        assertNotNull(student1, "not null");
    }

    @Test
    public void deleteStudentHttpRequest() throws Exception {

        assertTrue(studentDao.findById(1).isPresent());

        mockMvc.perform(MockMvcRequestBuilders.delete("/student/{id}",1))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(0))
        );

        assertFalse(studentDao.findById(1).isPresent());
    }

    @Test
    public void deleteStudentHttpErrorPage() throws Exception {

        assertFalse(studentDao.findById(0).isPresent());

        mockMvc.perform(MockMvcRequestBuilders.delete("/student/{id}",0))
                .andExpect(status().is4xxClientError())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("Student or Grade was not found"))
        );
    }

    @Test
    public void getStudentInformationHttpRequest() throws Exception{

        Optional<CollegeStudent> student = studentDao.findById(1);

        assertTrue(student.isPresent());

        mockMvc.perform(MockMvcRequestBuilders.get("/studentInformation/{id}",1))
                .andExpect(status().isOk())
                .andExpect(content().contentType(APPLICATION_JSON_UTF8))
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.firstname", is("Edward")))
                .andExpect(jsonPath("$.lastname", is("Teach")))
                .andExpect(jsonPath("$.emailAddress", is("teach@seha.com"))
        );
    }

    @Test
    public void getStudentInformationHttpRequestEmptyResponse() throws Exception {

        Optional<CollegeStudent> student = studentDao.findById(0);

        assertTrue(student.isEmpty());

        mockMvc.perform(MockMvcRequestBuilders.get("/studentInformation/{id}",0))
                .andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("Student or Grade was not found"))
        );
    }

    @Test
    public void createValidGradeHttpRequest() throws Exception {

        mockMvc.perform(MockMvcRequestBuilders.post("/grades")
                .contentType(APPLICATION_JSON_UTF8)
                .param("grade", "85.00")
                .param("gradeType", "math")
                .param("studentId", "1")
        ).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.firstname", is("Edward")))
                .andExpect(jsonPath("$.lastname", is("Teach")))
                .andExpect(jsonPath("$.emailAddress", is("teach@seha.com")))
                .andExpect(jsonPath("$.studentGrades.mathGradeResults", hasSize(2))
        );
    }

    @Test
    public void createValidGradeHttpRequestButStudentDoesNotExist() throws Exception {

        assertTrue(studentDao.findById(0).isEmpty());

        mockMvc.perform(MockMvcRequestBuilders.post("/grades")
                .contentType(MediaType.APPLICATION_JSON)
                .param("grade", "85.00")
                .param("gradeType", "math")
                .param("studentId", "0")
        ).andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("Student or Grade was not found"))
        );

    }

    @Test
    public void createInValidGradeHttpRequestStudentDoesExist() throws Exception {

        mockMvc.perform(MockMvcRequestBuilders.post("/grades")
                        .contentType(MediaType.APPLICATION_JSON)
                        .param("grade", "85.00")
                        .param("gradeType", "music")
                        .param("studentId", "1")
        ).andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("Student or Grade was not found"))
        );
    }

    @Test
    public void deleteAValidGradeHttpRequest() throws Exception{

        Optional<MathGrade> mathGrade = mathGradesDao.findById(1);

        assertTrue(mathGrade.isPresent());

        mockMvc.perform(MockMvcRequestBuilders
                .delete("/grades/{id}/{gradeType}", 1,"math")
        ).andExpect(status().isOk())
                .andExpect(content().contentType(APPLICATION_JSON_UTF8))
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.firstname", is("Edward")))
                .andExpect(jsonPath("$.lastname", is("Teach")))
                .andExpect(jsonPath("$.emailAddress", is("teach@seha.com")))
                .andExpect(jsonPath("$.studentGrades.mathGradeResults", hasSize(0))
        );
    }

    @Test
    public void deleteAValidGradeHttpRequestButStudentDoesNotExist() throws Exception {

        mockMvc.perform(MockMvcRequestBuilders
                .delete("/grades/{id}/{gradeType}", 0,"math")
        ).andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("Student or Grade was not found"))
        );
    }

    @Test
    public void deleteInvalidGradeHttpRequestStudentDoesExist() throws Exception {

        mockMvc.perform(MockMvcRequestBuilders
                        .delete("/grades/{id}/{gradeType}", 1,"music")
                ).andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("Student or Grade was not found"))
        );
    }

}
