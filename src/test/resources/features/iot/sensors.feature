Feature: IoT Kitchen Sensors Management
  As a restaurant operations manager
  I want to register, update, and delete IoT sensors reliably
  So that kitchen temperature and humidity thresholds are monitored continuously

  Scenario: Register a temperature sensor and publish its domain event
    Given a valid sensor registration payload for "Kitchen Probe 1" of type "Temperature"
    When the sensor is registered in the operations service
    Then the sensor registration succeeds and publishes its domain event

  Scenario: Update an existing sensor threshold and reading
    Given an existing sensor with id 1 named "Kitchen Probe 1" of type "Temperature"
    When sensor 1 is updated to name "Freezer Probe" with value -5.0
    Then sensor 1 reflects name "Freezer Probe" and its update event is published

  Scenario: Reject updating a sensor that does not exist
    Given no sensor exists with id 99
    When updating sensor 99 is attempted
    Then the sensor operation fails as sensor not found

  Scenario: Delete an existing sensor and reject deleting a non-existent sensor
    Given an existing sensor with id 1 named "Kitchen Probe 1" of type "Temperature"
    When deleting sensor 1 is requested
    Then sensor 1 is deleted from the repository
    Given no sensor exists with id 99
    When deleting sensor 99 is attempted
    Then the sensor operation fails as sensor not found
