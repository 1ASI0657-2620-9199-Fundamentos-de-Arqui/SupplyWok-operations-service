package aurora.supply_wok.platform.iot.acceptance;

import aurora.supply_wok.platform.iot.application.internal.commandservices.SensorCommandServiceImpl;
import aurora.supply_wok.platform.iot.domain.model.aggregates.Sensor;
import aurora.supply_wok.platform.iot.domain.model.commands.CreateSensorCommand;
import aurora.supply_wok.platform.iot.domain.model.commands.DeleteSensorCommand;
import aurora.supply_wok.platform.iot.domain.model.commands.UpdateSensorCommand;
import aurora.supply_wok.platform.iot.domain.model.valueobjects.ESensorType;
import aurora.supply_wok.platform.iot.infrastructure.persistence.jpa.repositories.SensorPersistenceRepository;
import aurora.supply_wok.platform.shared.domain.exceptions.ResourceNotFoundException;
import aurora.supply_wok.platform.shared.infrastructure.events.DomainEventPublisher;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.mockito.Mockito;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class SensorSteps {

    private SensorPersistenceRepository sensorRepository;
    private DomainEventPublisher domainEventPublisher;
    private SensorCommandServiceImpl sensorCommandService;

    private CreateSensorCommand createCommand;
    private Optional<Sensor> updatedSensor;
    private Exception lastException;

    @Before
    public void setUp() {
        sensorRepository = Mockito.mock(SensorPersistenceRepository.class);
        domainEventPublisher = Mockito.mock(DomainEventPublisher.class);
        sensorCommandService = new SensorCommandServiceImpl(sensorRepository, domainEventPublisher);
        updatedSensor = Optional.empty();
        lastException = null;
    }

    @Given("a valid sensor registration payload for {string} of type {string}")
    public void aValidSensorRegistrationPayload(String name, String type) {
        createCommand = new CreateSensorCommand(name, 0.0, 100.0, true, 25.0, ESensorType.valueOf(type));
    }

    @When("the sensor is registered in the operations service")
    public void theSensorIsRegistered() {
        sensorCommandService.handle(createCommand);
    }

    @Then("the sensor registration succeeds and publishes its domain event")
    public void sensorRegistrationSucceedsAndPublishesEvent() {
        verify(sensorRepository).save(any(Sensor.class));
        verify(domainEventPublisher).publishAndClear(any(Sensor.class));
    }

    @Given("an existing sensor with id {long} named {string} of type {string}")
    public void anExistingSensorWithId(Long sensorId, String name, String type) {
        var sensor = new Sensor(name, 0.0, 100.0, true, 25.0, ESensorType.valueOf(type));
        when(sensorRepository.findById(sensorId)).thenReturn(Optional.of(sensor));
        when(sensorRepository.existsById(sensorId)).thenReturn(true);
    }

    @When("sensor {long} is updated to name {string} with value {double}")
    public void sensorIsUpdated(Long sensorId, String newName, Double newValue) {
        var command = new UpdateSensorCommand(sensorId, newName, -20.0, 40.0, true, newValue, ESensorType.Temperature);
        updatedSensor = sensorCommandService.handle(command);
    }

    @Then("sensor {long} reflects name {string} and its update event is published")
    public void sensorReflectsNameAndPublishesEvent(Long sensorId, String expectedName) {
        assertThat(updatedSensor).isPresent();
        assertThat(updatedSensor.get().getName()).isEqualTo(expectedName);
        verify(sensorRepository).save(updatedSensor.get());
        verify(domainEventPublisher).publishAndClear(updatedSensor.get());
    }

    @Given("no sensor exists with id {long}")
    public void noSensorExistsWithId(Long sensorId) {
        when(sensorRepository.findById(sensorId)).thenReturn(Optional.empty());
        when(sensorRepository.existsById(sensorId)).thenReturn(false);
    }

    @When("updating sensor {long} is attempted")
    public void updatingSensorIsAttempted(Long sensorId) {
        try {
            var command = new UpdateSensorCommand(sensorId, "Missing", -10.0, 90.0, true, 15.0, ESensorType.Temperature);
            sensorCommandService.handle(command);
        } catch (Exception ex) {
            lastException = ex;
        }
    }

    @When("deleting sensor {long} is requested")
    public void deletingSensorIsRequested(Long sensorId) {
        sensorCommandService.handle(new DeleteSensorCommand(sensorId));
    }

    @When("deleting sensor {long} is attempted")
    public void deletingSensorIsAttempted(Long sensorId) {
        try {
            sensorCommandService.handle(new DeleteSensorCommand(sensorId));
        } catch (Exception ex) {
            lastException = ex;
        }
    }

    @Then("the sensor operation fails as sensor not found")
    public void sensorOperationFailsAsNotFound() {
        assertThat(lastException).isInstanceOf(ResourceNotFoundException.class);
    }

    @Then("sensor {long} is deleted from the repository")
    public void sensorIsDeletedFromRepository(Long sensorId) {
        verify(sensorRepository).deleteById(sensorId);
    }
}
