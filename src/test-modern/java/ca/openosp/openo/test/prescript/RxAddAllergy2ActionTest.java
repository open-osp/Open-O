package ca.openosp.openo.test.prescript;

import ca.openosp.openo.commn.dao.AllergyDao;
import ca.openosp.openo.commn.dao.PartialDateDao;
import ca.openosp.openo.commn.model.Allergy;
import ca.openosp.openo.log.LogAction;
import ca.openosp.openo.managers.SecurityInfoManager;
import ca.openosp.openo.prescript.data.RxPatientData;
import ca.openosp.openo.prescript.pageUtil.RxAddAllergy2Action;
import ca.openosp.openo.utility.LoggedInInfo;
import ca.openosp.openo.utility.SpringUtils;
import com.opensymphony.xwork2.ActionContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RxAddAllergy2ActionTest {

    private MockedStatic<SpringUtils> springUtils;
    private MockedStatic<LogAction> logAction;
    private SecurityInfoManager securityInfoManager;
    private RxPatientData.Patient patient;

    @BeforeEach
    void setUp() {
        securityInfoManager = mock(SecurityInfoManager.class);
        springUtils = mockStatic(SpringUtils.class);
        springUtils.when(() -> SpringUtils.getBean(SecurityInfoManager.class)).thenReturn(securityInfoManager);
        springUtils.when(() -> SpringUtils.getBean(AllergyDao.class)).thenReturn(mock(AllergyDao.class));
        springUtils.when(() -> SpringUtils.getBean(PartialDateDao.class)).thenReturn(mock(PartialDateDao.class));
        logAction = mockStatic(LogAction.class);

        when(securityInfoManager.hasPrivilege(
                nullable(LoggedInInfo.class), eq("_allergy"), eq("w"), nullable(String.class)))
                .thenReturn(true);

        patient = mock(RxPatientData.Patient.class);
        when(patient.getDemographicNo()).thenReturn(42);
    }

    @AfterEach
    void tearDown() {
        if (logAction != null) {
            logAction.close();
        }
        if (springUtils != null) {
            springUtils.close();
        }
    }

    @Test
    void atcClassAllergyUsesAtcCodeDirectlyWithoutDrugLookup() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("Patient", patient);
        request.setSession(session);
        request.setParameter("ID", "L01XE50");
        request.setParameter("name", "ABEMACICLIB");
        request.setParameter("type", "8");
        request.setParameter("reactionDescription", "Rash");
        request.setParameter("startDate", "");
        MockHttpServletResponse response = new MockHttpServletResponse();
        Map<String, Object> sessionMap = new HashMap<>();
        sessionMap.put("Patient", patient);
        ActionContext context = ActionContext.of()
                .withServletRequest(request)
                .withServletResponse(response)
                .withSession(sessionMap);
        ActionContext.bind(context);

        RxAddAllergy2Action action = new RxAddAllergy2Action();
        String result = action.execute();

        assertEquals("success", result);
        ArgumentCaptor<Allergy> captor = ArgumentCaptor.forClass(Allergy.class);
        verify(patient).addAllergy(any(Date.class), captor.capture());
        Allergy saved = captor.getValue();
        assertEquals("ABEMACICLIB", saved.getDescription());
        assertEquals("L01XE50", saved.getAtc());
    }
}
